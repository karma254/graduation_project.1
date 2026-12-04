"""Local desktop dashboard for the ESP32-C3 USB temperature stream."""
import argparse
from collections import deque
from datetime import datetime, timedelta, timezone
import csv
import json
import math
from pathlib import Path
import queue
import sys
import threading
import time
import tkinter as tk
from tkinter import filedialog, messagebox, ttk

PROJECT = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(PROJECT / '.runtime' / 'embedded-tools' / 'python'))
import serial
from serial.tools import list_ports

BG = '#F2F5F8'
WHITE = '#FFFFFF'
INK = '#203349'
MUTED = '#738399'
TEAL = '#008B83'
ORANGE = '#D77925'
CHINA = timezone(timedelta(hours=8))
STALE_SECONDS = 8
SETTINGS = PROJECT / '.runtime' / 'embedded-tools' / 'temperature-ui-settings.json'


def parse_sample(raw):
    """Ignore boot messages; reject malformed or physically invalid readings."""
    try:
        data = json.loads(raw)
    except (ValueError, TypeError):
        return None
    if not isinstance(data, dict) or not isinstance(data.get('status'), str):
        return None
    if data['status'] == 'ok':
        value = data.get('temperature_c')
        if isinstance(value, bool) or not isinstance(value, (float, int)):
            return None
        if not math.isfinite(value) or not -55 <= value <= 125:
            return None
        return {'status': 'ok', 'temperature_c': float(value)}
    if data['status'] in ('sensor_not_found', 'read_failed', 'multiple_sensors'):
        return {'status': data['status']}
    return None


def clock_at(timestamp):
    return datetime.fromtimestamp(timestamp, CHINA).strftime('%H:%M:%S')


class SerialReader(threading.Thread):
    def __init__(self, port, generation, events):
        super().__init__(daemon=True)
        self.port = port
        self.generation = generation
        self.events = events
        self.stop_event = threading.Event()

    def emit(self, kind, value=None):
        self.events.put((self.generation, kind, value))

    def run(self):
        while not self.stop_event.is_set():
            try:
                with serial.Serial() as connection:
                    connection.port = self.port
                    connection.baudrate = 115200
                    connection.timeout = 0.5
                    connection.dtr = False
                    connection.rts = False
                    connection.open()
                    self.emit('connected')
                    while not self.stop_event.is_set():
                        raw = connection.read_until(b'\n', size=4096)
                        if not raw or not raw.endswith(b'\n'):
                            continue
                        sample = parse_sample(raw.decode('utf-8', errors='replace'))
                        if sample:
                            self.emit('sample', (time.time(), time.monotonic(), sample))
            except (serial.SerialException, OSError) as error:
                if not self.stop_event.is_set():
                    self.emit('error', str(error))
            if not self.stop_event.is_set():
                self.stop_event.wait(2)


class TemperatureUI:
    def __init__(self, root, preferred_port='COM3', check_seconds=0):
        self.root = root
        self.root.title('温度监测台 · ESP32 实时采集')
        self.root.geometry('1100x760')
        self.root.minsize(1000, 720)
        self.root.configure(bg=BG)
        self.root.option_add('*Font', ('Microsoft YaHei UI', 10))
        self.events = queue.Queue()
        self.reader = None
        self.generation = 0
        self.connected = False
        self.last_good_monotonic = None
        self.last_sample_monotonic = None
        self.connected_at = None
        self.last_value = None
        self.last_stamp = None
        self.latest_status = None
        self.points = deque(maxlen=900)
        self.records = deque(maxlen=20000)
        self.count = 0
        self.low = None
        self.high = None
        self.threshold = 30.0
        self.closed = False
        self.check_seconds = check_seconds
        self.preferred_port = preferred_port
        try:
            settings = json.loads(SETTINGS.read_text(encoding='utf-8'))
            value = float(settings.get('threshold', 30))
            if math.isfinite(value) and -55 <= value <= 125:
                self.threshold = value
        except (OSError, ValueError, TypeError, AttributeError):
            pass
        self.build()
        self.refresh_ports()
        self.root.protocol('WM_DELETE_WINDOW', self.close)
        self.root.after(150, self.poll)
        self.root.after(300, self.auto_connect)
        if check_seconds:
            self.root.update_idletasks()
            self.root.withdraw()
            self.root.after(int(check_seconds * 1000), self.finish_check)
        else:
            self.root.after(100, self.root.deiconify)

    def label(self, parent, text='', size=10, color=INK, bg=WHITE, bold=False, **kw):
        return tk.Label(parent, text=text, bg=bg, fg=color,
                        font=('Microsoft YaHei UI', size, 'bold' if bold else 'normal'), **kw)

    def button(self, parent, text, command, primary=False):
        return tk.Button(parent, text=text, command=command, relief='flat', bd=0,
                         bg=TEAL if primary else '#EDF2F6',
                         fg=WHITE if primary else INK, activebackground='#DDE8ED',
                         cursor='hand2', padx=17, pady=8)

    def build(self):
        outer = tk.Frame(self.root, bg=BG)
        outer.pack(fill='both', expand=True, padx=25, pady=22)
        outer.columnconfigure(0, weight=1)
        outer.rowconfigure(2, weight=1)
        header = tk.Frame(outer, bg=BG)
        header.grid(row=0, column=0, sticky='ew')
        self.label(header, '温度监测台', 25, bg=BG, bold=True).pack(side='left')
        self.label(header, 'DS18B20  /  真实探头采集', 11, MUTED, BG).pack(side='left', padx=20, pady=(12, 0))
        self.badge = self.label(header, '●  未连接', 11, MUTED, BG, bold=True)
        self.badge.pack(side='right', pady=(12, 0))

        bar = tk.Frame(outer, bg=WHITE, padx=16, pady=12)
        bar.grid(row=1, column=0, sticky='ew', pady=(19, 18))
        self.label(bar, '设备端口').pack(side='left', padx=(0, 10))
        self.port = tk.StringVar(value=self.preferred_port)
        self.ports_box = ttk.Combobox(bar, textvariable=self.port, width=10, state='readonly')
        self.ports_box.pack(side='left')
        self.button(bar, '刷新', self.refresh_ports).pack(side='left', padx=8)
        self.connect_button = self.button(bar, '连接设备', self.toggle, True)
        self.connect_button.pack(side='left')
        self.label(bar, '超温提示', color=MUTED).pack(side='left', padx=(25, 8))
        self.threshold_text = tk.StringVar(value=f'{self.threshold:g}')
        tk.Entry(bar, textvariable=self.threshold_text, width=5, relief='solid',
                 bd=1, justify='center', fg=INK).pack(side='left', ipady=5)
        self.label(bar, '°C').pack(side='left', padx=5)
        self.button(bar, '应用', self.apply_threshold).pack(side='left', padx=5)

        body = tk.Frame(outer, bg=BG)
        body.grid(row=2, column=0, sticky='nsew')
        body.columnconfigure(0, weight=3, minsize=285)
        body.columnconfigure(1, weight=7, minsize=550)
        body.rowconfigure(0, weight=1)
        left = tk.Frame(body, bg=WHITE, padx=22, pady=18)
        left.grid(row=0, column=0, sticky='nsew', padx=(0, 16))
        self.label(left, '当前温度', 12, MUTED).pack(anchor='w')
        self.value = self.label(left, '—', 55, TEAL, bold=True)
        self.value.pack(anchor='w', pady=(10, 0))
        self.label(left, '摄氏度  °C', 12, MUTED).pack(anchor='w')
        self.state = self.label(left, '等待设备连接', 12, MUTED, '#EFF3F6', padx=12, pady=8)
        self.state.pack(anchor='w', pady=(18, 9))
        self.last = self.label(left, '尚无有效读数', 10, MUTED, wraplength=240, justify='left')
        self.last.pack(anchor='w')
        tk.Frame(left, bg='#E7EDF2', height=1).pack(fill='x', pady=16)
        stats = tk.Frame(left, bg=WHITE)
        stats.pack(fill='x')
        for column in (0, 1):
            stats.columnconfigure(column, weight=1)
        self.label(stats, '最低温度', 10, MUTED).grid(row=0, column=0, sticky='w')
        self.label(stats, '最高温度', 10, MUTED).grid(row=0, column=1, sticky='w')
        self.minimum = self.label(stats, '—', 19, bold=True)
        self.maximum = self.label(stats, '—', 19, bold=True)
        self.minimum.grid(row=1, column=0, sticky='w', pady=5)
        self.maximum.grid(row=1, column=1, sticky='w', pady=5)
        self.total = self.label(left, '本次有效采样  0 条', 10, MUTED)
        self.total.pack(anchor='w', pady=(13, 0))
        right = tk.Frame(body, bg=WHITE, padx=20, pady=22)
        right.grid(row=0, column=1, sticky='nsew')
        title = tk.Frame(right, bg=WHITE)
        title.pack(fill='x')
        self.label(title, '实时温度趋势', 15, bold=True).pack(side='left')
        self.label(title, '● 温度   ┄ 提示阈值', 10, MUTED).pack(side='right')
        self.label(right, '自动更新 · 最多显示最近10分钟', 10, MUTED).pack(anchor='w', pady=(8, 0))
        self.canvas = tk.Canvas(right, bg=WHITE, highlightthickness=0)
        self.canvas.pack(fill='both', expand=True, pady=(15, 0))
        self.canvas.bind('<Configure>', lambda event: self.draw_chart())

        footer = tk.Frame(outer, bg=BG)
        footer.grid(row=3, column=0, sticky='ew', pady=(16, 0))
        self.hint = self.label(footer, '请连接开发板的 Type-C 数据线。', 10, MUTED, BG,
                               wraplength=680, justify='left')
        self.hint.pack(side='left')
        self.button(footer, '导出 CSV', self.export_csv).pack(side='right')
        self.label(outer, '本地 USB 监测 · 超温提示仅在本窗口显示，尚未写入原网站告警中心',
                   9, MUTED, BG).grid(row=4, column=0, sticky='w', pady=(12, 0))

    def refresh_ports(self):
        self.available = list(list_ports.comports())
        names = [item.device for item in self.available]
        self.ports_box['values'] = names
        if self.port.get() not in names:
            esp = [item.device for item in self.available if item.vid == 0x303A]
            self.port.set(esp[0] if len(esp) == 1 else (names[0] if names else ''))

    def auto_connect(self):
        # Only auto-connect to the known port or one uniquely identified ESP.
        esp = [item.device for item in self.available if item.vid == 0x303A]
        if self.preferred_port in [item.device for item in self.available]:
            self.port.set(self.preferred_port)
            self.toggle()
        elif len(esp) == 1:
            self.port.set(esp[0])
            self.toggle()

    def toggle(self):
        if self.reader:
            self.stop_reader()
            self.render_status('已断开', MUTED, '#EFF3F6')
            self.hint.config(text='连接已停止；重新连接后继续记录。')
            return
        port = self.port.get()
        if not port:
            self.hint.config(text='未找到串口。连接开发板后点击“刷新”。')
            return
        self.generation += 1
        self.connected = False
        self.last_sample_monotonic = None
        self.latest_status = None
        self.reader = SerialReader(port, self.generation, self.events)
        self.reader.start()
        self.connect_button.config(text='断开连接')
        self.ports_box.config(state='disabled')
        self.render_status('正在连接', MUTED, '#EFF3F6')

    def stop_reader(self):
        if self.reader:
            self.reader.stop_event.set()
            self.reader = None
        self.generation += 1
        self.connected = False
        self.ports_box.config(state='readonly')
        self.connect_button.config(text='连接设备')

    def render_status(self, label, color, background):
        self.state.config(text=label, fg=color, bg=background)
        self.badge.config(text='●  ' + label, fg=color)
        fresh = (self.connected and self.latest_status == 'ok'
                 and self.last_good_monotonic is not None
                 and time.monotonic() - self.last_good_monotonic < STALE_SECONDS)
        self.value.config(text=f'{self.last_value:.2f}' if fresh else '—', fg=color)

    def poll(self):
        if self.closed:
            return
        for _ in range(300):
            try:
                generation, kind, value = self.events.get_nowait()
            except queue.Empty:
                break
            if generation != self.generation:
                continue
            if kind == 'connected':
                self.connected = True
                self.connected_at = time.monotonic()
                self.latest_status = None
                self.render_status('等待温度数据', MUTED, '#EFF3F6')
                self.hint.config(text=f'{self.port.get()} 已连接，正在等待探头读数。')
            elif kind == 'error':
                self.connected = False
                self.render_status('连接中断', ORANGE, '#FFF2E6')
                self.hint.config(text=f'正在重试 {self.port.get()}。检查 USB，并关闭其他串口窗口。')
            elif kind == 'sample':
                stamp, monotonic, sample = value
                self.latest_status = sample['status']
                self.last_sample_monotonic = monotonic
                if sample['status'] == 'ok':
                    temperature = sample['temperature_c']
                    self.last_value, self.last_stamp = temperature, stamp
                    self.last_good_monotonic = monotonic
                    self.count += 1
                    self.low = temperature if self.low is None else min(self.low, temperature)
                    self.high = temperature if self.high is None else max(self.high, temperature)
                    self.points.append((stamp, temperature))
                    self.records.append((stamp, temperature))
                    self.minimum.config(text=f'{self.low:.2f} °C')
                    self.maximum.config(text=f'{self.high:.2f} °C')
                    self.total.config(text=f'本次有效采样  {self.count:,} 条')
                    self.last.config(text=f'最近更新  {clock_at(stamp)}')
                    self.update_temperature_state()
                    self.draw_chart()
                else:
                    names = {'sensor_not_found': '未找到温度探头', 'read_failed': '探头读取失败',
                             'multiple_sensors': '检测到多支探头'}
                    self.render_status(names[sample['status']], ORANGE, '#FFF2E6')
                    self.hint.config(text='请先断开 USB，再检查探头、端子和三路接线。')
                    if self.last_value is not None:
                        self.last.config(text=f'上次有效值 {self.last_value:.2f} °C · {clock_at(self.last_stamp)}')
        if self.connected:
            reference = self.last_sample_monotonic or self.connected_at
            if reference is not None and time.monotonic() - reference >= STALE_SECONDS:
                self.render_status('数据已中断', ORANGE, '#FFF2E6')
                self.hint.config(text='超过8秒没有新读数。检查连接或按一下开发板 RESET。')
                if self.last_value is not None:
                    self.last.config(text=f'上次有效值 {self.last_value:.2f} °C · {clock_at(self.last_stamp)}')
        self.root.after(150, self.poll)

    def update_temperature_state(self):
        if self.last_value is None:
            return
        if self.last_value >= self.threshold:
            self.render_status('温度超过提示值', ORANGE, '#FFF2E6')
            self.hint.config(text=f'当前温度达到 {self.threshold:g} °C 提示值；降温后自动恢复。')
        else:
            self.render_status('实时采集中', TEAL, '#E7F5F1')
            self.hint.config(text=f'{self.port.get()} · 正在接收真实探头数据，提示阈值 {self.threshold:g} °C。')

    def apply_threshold(self):
        try:
            value = float(self.threshold_text.get())
            if not math.isfinite(value) or not -55 <= value <= 125:
                raise ValueError()
        except ValueError:
            messagebox.showerror('温度范围', '请输入 -55 至 125 之间的温度。', parent=self.root)
            return
        self.threshold = value
        try:
            SETTINGS.parent.mkdir(parents=True, exist_ok=True)
            SETTINGS.write_text(json.dumps({'threshold': value}), encoding='utf-8')
        except OSError:
            pass
        if self.connected and self.latest_status == 'ok' and self.last_good_monotonic is not None:
            if time.monotonic() - self.last_good_monotonic < STALE_SECONDS:
                self.update_temperature_state()
        self.draw_chart()

    def draw_chart(self):
        c = self.canvas
        c.delete('all')
        width, height = c.winfo_width(), c.winfo_height()
        if width < 150 or height < 100:
            return
        left, top, right, bottom = 58, 20, width - 20, height - 40
        now = time.time()
        visible = [(stamp, value) for stamp, value in self.points if stamp >= now - 600]
        if not visible:
            c.create_text(width / 2, height / 2, text='连接探头后，温度曲线将在这里出现',
                          fill=MUTED, font=('Microsoft YaHei UI', 11))
            return
        start = max(now - 600, min(visible[0][0], now - 30))
        values = [value for _, value in visible] + [self.threshold]
        lo, hi = min(values), max(values)
        padding = max(1, (hi - lo) * 0.18)
        lo, hi = lo - padding, hi + padding
        def xy(stamp, value):
            return (left + (stamp - start) / max(1, now - start) * (right - left),
                    bottom - (value - lo) / (hi - lo) * (bottom - top))
        for i in range(5):
            value = lo + (hi - lo) * i / 4
            y = xy(now, value)[1]
            c.create_line(left, y, right, y, fill='#E8EEF3')
            c.create_text(left - 10, y, text=f'{value:.1f}°', anchor='e', fill=MUTED,
                          font=('Microsoft YaHei UI', 9))
        for i in range(4):
            stamp = start + (now - start) * i / 3
            x = xy(stamp, lo)[0]
            c.create_text(x, bottom + 23, text=clock_at(stamp), fill=MUTED,
                          font=('Microsoft YaHei UI', 9))
        y = xy(now, self.threshold)[1]
        c.create_line(left, y, right, y, fill='#D9A15F', dash=(5, 5))
        c.create_text(right - 4, y - 11, text=f'提示 {self.threshold:g}°C', anchor='e',
                      fill=ORANGE, font=('Microsoft YaHei UI', 9))
        # Break the line over missing intervals instead of filling gaps with data.
        segment, previous = [], None
        for stamp, value in visible:
            if previous is not None and stamp - previous > STALE_SECONDS:
                if len(segment) >= 4:
                    c.create_line(*segment, fill=TEAL, width=3)
                segment = []
            segment.extend(xy(stamp, value))
            previous = stamp
        if len(segment) >= 4:
            c.create_line(*segment, fill=TEAL, width=3)
        x, y = xy(*visible[-1])
        c.create_oval(x - 5, y - 5, x + 5, y + 5, fill=TEAL, outline=WHITE, width=2)

    def export_csv(self):
        if not self.records:
            messagebox.showinfo('导出数据', '收到有效温度后即可导出。', parent=self.root)
            return
        path = filedialog.asksaveasfilename(parent=self.root, title='保存温度数据',
                    defaultextension='.csv', filetypes=[('CSV', '*.csv')],
                    initialfile='temperature-' + datetime.now(CHINA).strftime('%Y%m%d-%H%M%S') + '.csv')
        if not path:
            return
        try:
            with open(path, 'w', newline='', encoding='utf-8-sig') as output:
                writer = csv.writer(output)
                writer.writerow(['collected_at_utc8', 'temperature_c'])
                for stamp, value in self.records:
                    writer.writerow([datetime.fromtimestamp(stamp, CHINA).isoformat(), f'{value:.2f}'])
            self.hint.config(text=f'已导出 {len(self.records)} 条数据。')
        except OSError as error:
            messagebox.showerror('导出失败', str(error), parent=self.root)

    def finish_check(self):
        self.root.deiconify()
        self.root.update()
        self.root.update_idletasks()
        self.draw_chart()
        print(json.dumps({'connected': self.connected, 'samples': self.count,
                          'temperature_c': self.last_value, 'status': self.latest_status,
                          'chart_items': len(self.canvas.find_all()),
                          'canvas_size': [self.canvas.winfo_width(), self.canvas.winfo_height()],
                          'window': self.root.geometry(), 'window_state': self.root.state(),
                          'viewable': bool(self.root.winfo_viewable()),
                          'footer_visible': bool(self.hint.winfo_viewable())}), flush=True)
        self.close()

    def close(self):
        self.closed = True
        if self.reader:
            self.reader.stop_event.set()
            self.reader.join(timeout=1.5)
        self.root.destroy()


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--port', default='COM3')
    parser.add_argument('--check-seconds', type=float, default=0,
                        help='Hidden live-hardware smoke check; exit after N seconds.')
    args = parser.parse_args()
    root = tk.Tk()
    TemperatureUI(root, args.port, args.check_seconds)
    root.mainloop()


if __name__ == '__main__':
    main()
