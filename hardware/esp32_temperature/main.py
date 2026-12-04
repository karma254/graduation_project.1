"""ESP32-C3 / MicroPython: DS18B20 on GPIO4, USB JSON output only."""
from machine import Pin
import ds18x20
import json
import math
import onewire
import time

SENSOR_PIN = 4
sensor = ds18x20.DS18X20(onewire.OneWire(Pin(SENSOR_PIN)))

while True:
    try:
        addresses = sensor.scan()
        if len(addresses) != 1:
            print(json.dumps({
                "status": "sensor_not_found" if not addresses else "multiple_sensors",
                "sensor_count": len(addresses), "gpio": SENSOR_PIN,
            }))
            time.sleep_ms(2000)
            continue
        sensor.convert_temp()
        time.sleep_ms(800)  # DS18B20 12-bit conversion needs up to 750 ms.
        temperature = sensor.read_temp(addresses[0])
        if not math.isfinite(temperature) or not -55 <= temperature <= 125:
            raise ValueError("temperature outside DS18B20 range")
        print(json.dumps({
            "status": "ok", "temperature_c": round(temperature, 2),
            "uptime_ms": time.ticks_ms(),
        }))
    except (OSError, ValueError) as error:
        print(json.dumps({"status": "read_failed", "detail": str(error)}))
    time.sleep_ms(1000)
