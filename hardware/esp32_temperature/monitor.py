"""Read USB output without interrupting or replacing the board program."""
import argparse
from pathlib import Path
import sys
import time

PROJECT = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(PROJECT / '.runtime' / 'embedded-tools' / 'python'))
import serial

parser = argparse.ArgumentParser(description=__doc__)
parser.add_argument('--port', default='COM3')
parser.add_argument('--seconds', type=float, default=20)
args = parser.parse_args()

try:
    with serial.Serial() as connection:
        connection.port = args.port
        connection.baudrate = 115200
        connection.timeout = 1
        connection.dtr = False
        connection.rts = False
        connection.open()
        print(f'Listening to {args.port} for {args.seconds:g} seconds; Ctrl+C stops.')
        deadline = time.monotonic() + args.seconds
        while time.monotonic() < deadline:
            data = connection.readline()
            if data:
                print(data.decode('utf-8', errors='replace').rstrip(), flush=True)
except KeyboardInterrupt:
    pass
except serial.SerialException as error:
    print(f'Cannot read {args.port}: {error}', file=sys.stderr)
    sys.exit(1)
