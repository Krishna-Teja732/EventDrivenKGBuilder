import os
import argparse
import numpy as np
import pandas as pd
from io import TextIOWrapper

TOPOLOGY = [
    "ktree10",
    "ktree12",
]

FLOW_TUPLE = {
    "ecmpv2_ext": "(eth_dst)",
    "ecmpv1_ext": "(in_port eth_dst)",
    "ecmp_ext": "(eth_src eth_dst)",
}

METRICS = [
    "QueuingDelay(s)",
    "ExecutionTime(s)",
    "TotalTime(s)",
]

APPROACH = {"id": "with Hash ID", "no_id": "with rand ID"}


def init_arg_parse() -> argparse.ArgumentParser:
    parser = argparse.ArgumentParser(
        prog="Extract Event Processing Time, Queuing delay and Execution Time for raw data",
        description="Extract event metrics for different event rates for raw data and write it to csv file",
    )
    parser.add_argument("approach")
    parser.add_argument("output_file")
    parser.add_argument("-metrics_dir", default="metrics")
    parser.add_argument("-min_ev_rate", default=300)
    parser.add_argument("-max_ev_rate", default=1000)
    parser.add_argument("-step_ev_rate", default=100)

    return parser


def convert_ns_to_ms(data: pd.DataFrame) -> pd.DataFrame:
    columns = {
        "ExecutionTime(ns)": "ExecutionTime(ms)",
    }
    for column in columns.keys():
        data[column] = data[column].multiply(pow(10, -6))
    data = data.rename(columns=columns)
    return data


def convert_ns_to_s(data: pd.DataFrame) -> pd.DataFrame:
    columns = {
        "QueuingDelay(ns)": "QueuingDelay(s)",
        "TotalTime(ns)": "TotalTime(s)",
        "ExecutionTime(ns)": "ExecutionTime(s)",
    }
    for column in columns.keys():
        data[column] = data[column].multiply(pow(10, -9))
    data = data.rename(columns=columns)
    return data


def write_event_delay_stats(
    event_metrics: pd.DataFrame,
    topology,
    flow,
    rate,
    approach,
    output_file: TextIOWrapper,
):
    for metric in METRICS:
        output_file.write(
            f"{topo},{FLOW_TUPLE[flow]},{APPROACH[approach]},{rate},{metric},p99,{event_metrics[metric].quantile(0.99)}\n"
        )
        output_file.write(
            f"{topo},{FLOW_TUPLE[flow]},{APPROACH[approach]},{rate},{metric},median,{event_metrics[metric].quantile(0.50)}\n"
        )
        output_file.write(
            f"{topo},{FLOW_TUPLE[flow]},{APPROACH[approach]},{rate},{metric},average,{event_metrics[metric].mean()}\n"
        )
        output_file.flush()


if __name__ == "__main__":
    parser = init_arg_parse()
    args = parser.parse_args()
    output_file = args.output_file
    metrics_dir = args.metrics_dir
    min_rate = int(args.min_ev_rate)
    max_rate = int(args.max_ev_rate)
    step = int(args.step_ev_rate)
    approach = args.approach
    if approach not in APPROACH.keys():
        print("Approach can take one of the following values: {id, no_id}")
        exit(1)
    inp_file_modifier = f"_{approach}"

    if not os.path.isfile(output_file):
        with open(output_file, "w") as file:
            file.write(
                "Topology,Flow Tuple,Approach,Input Rate(events per sec),Metric,Statistic,StatisticValue\n"
            )
    output_file = open(output_file, "a")

    max_iters = (
        len(TOPOLOGY)
        * len(FLOW_TUPLE.keys())
        * len(list(range(min_rate, max_rate + 1, step)))
    )
    iteration = 0
    for topo in TOPOLOGY:
        for flow in FLOW_TUPLE.keys():
            for rate in range(min_rate, max_rate + 1, step):
                exp = f"{topo}{flow}"
                print(f"Progress {iteration / max_iters * 100:0.2f}%", end="\r")
                event_metrics = pd.read_csv(
                    f"./{metrics_dir}/event_metrics_{exp}_{rate}{inp_file_modifier}.csv",
                    na_filter=True,
                    parse_dates=["TimeStamp"],
                )
                event_metrics = convert_ns_to_s(event_metrics)
                write_event_delay_stats(
                    event_metrics, topo, flow, rate, approach, output_file
                )
                iteration += 1

    output_file.close()
