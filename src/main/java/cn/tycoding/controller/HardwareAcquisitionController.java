package cn.tycoding.controller;

import cn.tycoding.entity.Result;
import cn.tycoding.hardware.HardwareAcquisitionService;
import cn.tycoding.hardware.HardwareAcquisitionStore;
import cn.tycoding.hardware.HardwareSettings;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/hardware")
public class HardwareAcquisitionController {
    private final HardwareAcquisitionService collector;
    private final HardwareAcquisitionStore store;

    public HardwareAcquisitionController(HardwareAcquisitionService collector, HardwareAcquisitionStore store) {
        this.collector = collector; this.store = store;
    }

    private Result result(Object data) {
        Result response = new Result(true, "操作成功"); response.setData(data); return response;
    }

    @GetMapping("/settings") public Result settings() { return result(collector.getSettings()); }
    @PutMapping("/settings") public Result save(@RequestBody HardwareSettings settings) { return result(collector.saveSettings(settings)); }
    @GetMapping("/ports") public Result ports() { return result(collector.ports()); }
    @GetMapping("/status") public Result status() { return result(collector.status()); }
    @PostMapping("/start") public Result start() { return result(collector.start()); }
    @PostMapping("/stop") public Result stop() { return result(collector.stop()); }
    @GetMapping("/history") public Result history(@RequestParam(defaultValue = "10") int minutes) { return result(store.history(minutes)); }
    @GetMapping("/episodes") public Result episodes() { return result(store.episodes()); }
}
