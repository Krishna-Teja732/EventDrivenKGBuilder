import os
import subprocess
import psutil
import signal
import numpy as np
from time import sleep
from pathlib import Path
from subprocess import Popen

import send_requests

EXPERIMENTS = ["ktree10ecmpv2", "ktree10ecmpv1", "ktree10ecmp"]
EVENT_RATES = np.arange(100, 1100, 100) 


def do_exp(name, rate, count = 10):
    for iteration in range(count):
        proc = Popen(["chrt", "-f", "99", "java", "-jar", pdir.joinpath("build", "libs", "kgbuilder-0.0.1-SNAPSHOT.jar").absolute()])
        process = psutil.Process(proc.pid)
        print(f"\n----------------Starting KG Builder pid: {proc.pid} ----------------\n")
        sleep(30)

        print(f"\n----------------Sending KG events: Iteration {iteration}, rate: {rate} ----------------\n")

        send_requests.main(name, rate, True)

        print(f"\n----------------Waiting for KG Builder to complete----------------\n")
        idle_count = 0
        while idle_count <= 30:
            sleep(1)
            if (process.cpu_percent() <= 1):
                idle_count += 1
            else: 
                idle_count = 0

        sleep(60)
        process.send_signal(signal.SIGINT)
        sleep(10)
        print("\n----------------Terminating KG Builder----------------\n")

        # Stop docker
        # Remove ../docker/neo4j/data folder
        # Restart docker

    sleep(10)
    for file in ["event_metrics", "node_info", "event_info"]:
        file_path = cur_dir.joinpath("debug", f"{file}.csv")
        new_location = cur_dir.joinpath("metrics", f"{file}_{name}_{rate}_id.csv")
        subprocess.run(["mv", "-v", file_path, new_location])


if __name__ == "__main__":
    cur_dir = Path(os.path.realpath(__file__)).parent.absolute()
    pdir = cur_dir.parent.absolute()

    for name in EXPERIMENTS:
        for rate in EVENT_RATES:
            do_exp(name, rate, 10)
