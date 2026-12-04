# ESP32-C3 真实温度读取

第一步使用 MicroPython 通过 USB 输出 DS18B20 实测温度，暂不连接 Wi-Fi 或向网站提交数据。使用外接探头，不以开发板内部温度替代。

## 接线

| ESP32-C3 丝印 | 转接板 |
| --- | --- |
| 3.3 | VCC |
| G | GND |
| 4（GPIO4） | DAT |

使用带上拉电阻的转接板。探头线的定义以商品说明为准。接线前拔掉 USB；面包板电源模块不参与供电。杜邦线颜色不决定功能，以两端丝印为准。

## 环境和运行

- 开发板 ESP32-C3 SuperMini，本次设备管理器识别为 COM3，重插后端口可能变化。
- 官方固件 `ESP32_GENERIC_C3-20260824-v1.29.0.bin`。
- 便携工具位于被 Git 忽略的 `.runtime/embedded-tools/`，不安装到系统 Python 环境。
- 完成首次 MicroPython 烧录后，将 `main.py` 保存到开发板根目录，上电自动运行。

本机已在 2026-11-09 完成固件写入和探头识别，GPIO4 找到一支 DS18B20，首次连续实测为 15.69°C（仅表示当时探头读数）。原始闪存备份位于 `.runtime/embedded-tools/board-backups/`。首次读取日志位于 `.runtime/embedded-tools/temperature-first-readings.log`。

后续 30 秒观察中，读数从约 15.69°C 上升至 23.88°C，读取状态持续为 `ok`，变化记录保存在 `.runtime/embedded-tools/temperature-followup-readings.log`。这验证了真实探头采集及温度变化响应，尚未验证网站接入或告警。

## 实时可视化界面

双击同目录的 `open-temperature-ui.cmd`，打开本地桌面窗口，自动连接 COM3。界面显示实时温度、最近最多10分钟的曲线、本次最高/最低值、连接及探头状态，支持 CSV 导出和自定义超温提示值。

没有新数据超过8秒时显示“数据已中断”，不会继续把旧值显示为当前温度。连接丢失后每2秒重试。端口变化可在界面中刷新并选择新端口。超温提示只在本窗口显示，尚未接入原网站或告警中心。CSV 最多导出当前窗口保留的最近20000条有效记录；关闭窗口后不保留历史。

打开前先关闭其他串口监视窗口，避免占用同一个 COM 口。开发板保持 USB 连接，无需重烧程序。退出窗口会释放串口。

若只想看纯文字，可双击 `view-temperature.cmd`，关闭窗口或按 Ctrl+C 停止。它只打开串口显示数据，不重新烧录。串口编号变化时需要修改该脚本中的 COM3。

从项目根目录运行（工具准备好后）：

```powershell
$env:PYTHONPATH = Join-Path (Get-Location) '.runtime/embedded-tools/python'
python -m mpremote connect COM3 fs cp hardware/esp32_temperature/main.py :main.py
python -m mpremote connect COM3 reset
python hardware/esp32_temperature/monitor.py --port COM3 --seconds 20
```

正常输出格式示例（不代表硬件已经验证成功）：

```json
{"status":"ok","temperature_c":24.75,"uptime_ms":6000}
```

- `sensor_not_found`：未找到探头，断电检查 GPIO4、供电、上拉电阻、面包板连通组及端子。
- `multiple_sensors`：本实验要求只连接一支探头。
- `read_failed`：读取或校验失败，不作为真实测量值使用。

先观察室温，再用手握住金属探头观察变化。电路板和接头保持干燥。上传程序和监视器不能同时占用串口。读到稳定温度之后再接网站。

## 官方资料

- 固件及烧录：<https://micropython.org/download/ESP32_GENERIC_C3/>
- DS18B20 操作：<https://docs.micropython.org/en/latest/esp32/quickref.html#onewire-driver>
