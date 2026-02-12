import argparse
import numpy as np
import pandas as pd
import seaborn as sns
import matplotlib.pyplot as plt

sns.set_theme(rc={"figure.figsize": (35, 7)})
sns.set(font_scale=2)

def convert_ns_to_ms(data: pd.DataFrame):
    columns = {
        "QueuingDelay(ns)": "QueuingDelay(ms)",
        "ExecutionTime(ns)": "ExecutionTime(ms)",
        "TotalTime(ns)": "TotalTime(ms)",
    }
    for column in columns.keys():
        data[column] = data[column].multiply(pow(10, -6))
    data = data.rename(columns=columns)
    return data


def convert_ns_to_s(data: pd.DataFrame):
    columns = {
        "QueuingDelay(ns)": "QueuingDelay(s)",
        "ExecutionTime(ns)": "ExecutionTime(s)",
        "TotalTime(ns)": "TotalTime(s)",
    }
    for column in columns.keys():
        data[column] = data[column].multiply(pow(10, -9))
    data = data.rename(columns=columns)
    return data


def compute_stats(
    event_info: pd.DataFrame,
    node_info: pd.DataFrame,
    event_metrics: pd.DataFrame,
    prefix,
):
    input_rate_per_second = [0]
    output_rate_per_second = [0]
    queue_size_history = [0]
    new_node_rate = [0]
    event_total_delay_per_sec = [0]
    event_q_delay_per_sec = [0]
    event_processing_delay_per_sec = [0]
    unique_node_ids = set()
    time_stamps = event_info["TimeStamp"]
    queued_events = event_info[event_info["EventPhase"] == "Queued"]
    finished_events = event_info[event_info["EventPhase"] == "Finished"]
    last_record = time_stamps[time_stamps.size - 1]
    start = time_stamps[0]
    end = time_stamps[0] + pd.to_timedelta(1, unit="s")
    while start <= last_record:
        input_event = queued_events[
            (queued_events["TimeStamp"] >= start) & (queued_events["TimeStamp"] < end)
        ]
        input_rate = input_event.shape[0]
        output_event = finished_events[
            (finished_events["TimeStamp"] >= start)
            & (finished_events["TimeStamp"] < end)
        ]
        output_event_rate = output_event.shape[0]
        node_ids = node_info[
            (node_info["TimeStamp"] >= start) & (node_info["TimeStamp"] < end)
        ]["NodeID"].to_numpy()
        node_ids = set(np.unique(node_ids))
        if queue_size_history[-1] + input_rate - output_event_rate < 0:
            queue_size_history.append(0)
        else:
            queue_size_history.append(
                queue_size_history[-1] + input_rate - output_event_rate
            )
        metrics_per_second = event_metrics[
            event_metrics["EventID"].isin(input_event["EventID"])
        ]
        t_delay, q_delay, process_delay = (
            metrics_per_second["TotalTime(ms)"],
            metrics_per_second["QueuingDelay(ms)"],
            metrics_per_second["ExecutionTime(ms)"],
        )
        event_total_delay_per_sec.append(t_delay.mean())
        event_q_delay_per_sec.append(q_delay.mean())
        event_processing_delay_per_sec.append(process_delay.mean())
        input_rate_per_second.append(input_rate)
        output_rate_per_second.append(output_event_rate)
        new_node_rate.append(len(node_ids - unique_node_ids))
        unique_node_ids = unique_node_ids.union(node_ids)
        start = end
        end = start + pd.to_timedelta(1, unit="s")

    all_metrics = np.hstack(
        (
            np.reshape(input_rate_per_second, (-1, 1)),
            np.reshape(output_rate_per_second, (-1, 1)),
            np.reshape(queue_size_history, (-1, 1)),
            np.reshape(new_node_rate, (-1, 1)),
            np.reshape(event_total_delay_per_sec, (-1, 1)),
            np.reshape(event_processing_delay_per_sec, (-1, 1)),
            np.reshape(event_q_delay_per_sec, (-1, 1)),
        )
    )
    all_metrics = pd.DataFrame(
        all_metrics,
        columns=[
            "EventInputRate",
            "EventOutputRate",
            "QueuedEvents",
            "NewNodeRate",
            "TotalDelay(ms)",
            "ExecutionTime(ms)",
            "QueueingDelay(ms)",
        ],
    )
    return all_metrics


def trim_inital_x_seconds(df: pd.DataFrame, x: int, time_frame: int):
    start = df["TimeStamp"][0]
    end = start + pd.to_timedelta(x, unit="s")
    df = df[df["TimeStamp"] > end].reset_index(drop=True)
    if time_frame != -1:
        start = end
        end = start + pd.to_timedelta(time_frame, unit="s")
        df = df[df["TimeStamp"] <= end].reset_index(drop=True)

    return df


def print_event_delay_stats(event_metrics: pd.DataFrame):
    event_metrics = event_metrics.drop(["TimeStamp"], axis=1)
    print("\n----------Counts----------")
    print(event_metrics.groupby("EventType").count()["EventID"])
    event_metrics = event_metrics.drop(["EventID"], axis=1)
    print("\n----------Max----------")
    print(event_metrics.groupby("EventType").max())
    print("\n----------Mean----------")
    print(event_metrics.groupby("EventType").mean())
    print("\n----------STD----------")
    print(event_metrics.groupby("EventType").std())
    print("\n----------Quant----------")
    print("P99 Total delay(ms): ", event_metrics["TotalTime(ms)"].quantile(0.99))
    print("P95 Total delay(ms): ", event_metrics["TotalTime(ms)"].quantile(0.95))
    print("P90 Total delay(ms): ", event_metrics["TotalTime(ms)"].quantile(0.90))
    print("P50 Total delay(ms): ", event_metrics["TotalTime(ms)"].quantile(0.50))

    event_rate = 200
    print(f"{event_rate},{event_metrics["TotalTime(ms)"].quantile(0.99)},p99")
    print(f"{event_rate},{event_metrics["TotalTime(ms)"].quantile(0.95)},p95")
    print(f"{event_rate},{event_metrics["TotalTime(ms)"].quantile(0.90)},p90")
    print(f"{event_rate},{event_metrics["TotalTime(ms)"].quantile(0.50)},p50")
    print("\n\n")


def plot_event_delay_stats(
    data: pd.DataFrame,
    prefix,
    trim_percent=0.5,
):
    # data = data[data["EventType"] == "CreateFlowRuleEvent"]
    trim_size = int(np.floor(data.shape[0] * (trim_percent / 100)))
    print("-------Plotting event processing delay statistics--------")
    print(f"Data shape before removing outliers: {data.shape}")
    if trim_size != 0:
        data = pd.DataFrame(data.sort_values("TotalTime(ms)")[trim_size:-trim_size])
    print(f"Removing {trim_percent}% outliers")
    print(f"Removing top {trim_size} and bottom {trim_size} outliers")
    print(f"Data shape after removing outliers: {data.shape}")

    fig, ax = plt.subplots()
    ax.set_xscale("log")
    plot = sns.boxenplot(data=data, y="EventType", x="TotalTime(ms)", showfliers=False)
    plot.get_figure().savefig(f"./plots/{prefix}_event_total_delay.png")
    plt.clf()

    fig, ax = plt.subplots()
    ax.set_xscale("log")
    plot = sns.boxenplot(
        data=data, y="EventType", x="QueuingDelay(ms)", showfliers=False
    )
    plot.get_figure().savefig(f"./plots/{prefix}_event_queuing_delay.png")
    plt.clf()

    fig, ax = plt.subplots()
    ax.set_xscale("log")
    plot = sns.boxenplot(
        data=data, y="EventType", x="ExecutionTime(ms)", showfliers=False
    )
    plot.get_figure().savefig(f"./plots/{prefix}_event_execution_time.png")
    plt.clf()


def plot_reqest_per_second_stats(data: pd.DataFrame, prefix):
    sns.set_theme(rc={"figure.figsize": (7, 7)})
    sns.set(font_scale=2)

    request_per_second = list()
    time_stamps = data[data["EventPhase"] == "Queued"]["TimeStamp"].reset_index(
        drop=True
    )
    last_record = time_stamps[time_stamps.size - 1]
    start = time_stamps[0]
    end = time_stamps[1] + pd.to_timedelta(1, unit="s")
    while start <= last_record:
        result = time_stamps[(time_stamps >= start) & (time_stamps < end)].size
        request_per_second.append(result)
        start = end
        end = start + pd.to_timedelta(1, unit="s")

    request_per_second = np.array(request_per_second)
    request_per_second = request_per_second[request_per_second != 0]
    request_per_second = pd.DataFrame(request_per_second, columns=["Events Per Second"])
    plot = sns.histplot(data=request_per_second, x="Events Per Second")
    plot.get_figure().savefig(f"./plots/{prefix}_request_per_second.png")
    plt.clf()

    sns.set_theme(rc={"figure.figsize": (35, 7)})
    sns.set(font_scale=2)


def plot_event_rate_per_second_stats(all_metrics: pd.DataFrame, prefix):
    # print("\n\n-------Correlation matrix-------")
    # print(all_metrics.corr())

    event_rates = all_metrics[["EventInputRate", "EventOutputRate"]]
    queue_size_history = all_metrics[["QueuedEvents"]]
    event_tdelay_per_second = all_metrics[["TotalDelay(ms)"]]
    new_node_rate = all_metrics[["NewNodeRate"]]

    plot = sns.lineplot(data=event_rates)
    plot.grid(False)
    plot.set_xlabel("Time in seconds")
    plot.set_ylabel("Event Rate per second")
    plot.legend(loc="upper left")
    second_ax = plot.axes.twinx()
    # second_ax.set_yscale("log")
    subplt = sns.lineplot(data=queue_size_history, ax=second_ax, palette=["r"])
    subplt.grid(False)
    subplt.set_ylabel("Number of Queued Events")
    plot.get_figure().savefig(f"./plots/{prefix}_event_rate_per_second.png")
    plt.clf()

    plot = sns.lineplot(data=event_tdelay_per_second)
    plot.set_xlabel("Time in seconds")
    plot.set_ylabel("Total delay in milli seconds")
    plot.legend(loc="upper left")
    second_ax = plot.axes.twinx()
    # second_ax.set_yscale("log")
    subplt = sns.lineplot(data=queue_size_history, ax=second_ax, palette=["r"])
    subplt.grid(False)
    subplt.set_ylabel("Number of Queued Events")
    plot.get_figure().savefig(f"./plots/{prefix}_delay_vs_queue.png")
    plt.clf()

    plot = sns.lineplot(data=new_node_rate)
    plot.set_xlabel("Time in seconds")
    plot.set_ylabel("New Node Rate per second")
    plot.legend(loc="upper left")
    second_ax = plot.axes.twinx()
    # second_ax.set_yscale("log")
    subplt = sns.lineplot(data=event_tdelay_per_second, ax=second_ax, palette=["r"])
    subplt.grid(False)
    subplt.set_ylabel("Total Delay in milli seconds")
    plot.get_figure().savefig(f"./plots/{prefix}_delay_vs_new_node_rate.png")
    plt.clf()

    return all_metrics


def plot_cdf(
    metric_to_compare: str,
    all_metrics_exp1: pd.DataFrame,
    all_metrics_exp2: pd.DataFrame | None,
    prefix1: str,
    prefix2: str | None,
    log_scale: bool = False,
):
    sns.set_theme(rc={"figure.figsize": (16, 9)})
    sns.set(font_scale=2)

    quantity1 = all_metrics_exp1[metric_to_compare].to_numpy()
    if all_metrics_exp2 is not None:
        quantity2 = all_metrics_exp2[metric_to_compare].to_numpy()

        max_len = max(len(quantity1), len(quantity2))
        quantity1 = np.append(quantity1, [np.nan] * (max_len - len(quantity1)))
        quantity2 = np.append(quantity2, [np.nan] * (max_len - len(quantity2)))

        data = np.hstack(
            (
                np.reshape(quantity1, (-1, 1)),
                np.reshape(quantity2, (-1, 1)),
            )
        )
        data = pd.DataFrame(
            data,
            columns=[
                f"{metric_to_compare}_{prefix1}",
                f"{metric_to_compare}_{prefix2}",
            ],
        )
    else:
        data = np.hstack(
            (
                np.reshape(quantity1, (-1, 1)),
            )
        )
        data = pd.DataFrame(
            data,
            columns=[
                f"{metric_to_compare}_{prefix1}",
            ],
        )

    fig, ax = plt.subplots()
    if log_scale:
        ax.set_xscale("log")
    plot = sns.ecdfplot(data)
    plot.set_xlabel(f"{metric_to_compare}")
    plot.set_ylabel("CDF")
    if prefix2 is not None:
        plot.get_figure().savefig(f"./plots/cdf_{metric_to_compare}_{prefix1}_vs_{prefix2}.png")
    else:
        plot.get_figure().savefig(f"./plots/{prefix1}_cdf_{metric_to_compare}.png")
    plt.clf()

    sns.set_theme(rc={"figure.figsize": (35, 7)})
    sns.set(font_scale=2)


if __name__ == "__main__":
    parser = argparse.ArgumentParser(
        prog="Plot statistics",
        description="Plot stats for given experiment",
    )

    parser.add_argument("exp_name")
    parser.add_argument("-compare")
    parser.add_argument("-metrics_dir", default="metrics")
    args = parser.parse_args()
    prefix1 = args.exp_name
    prefix2 = None
    all_metrics_exp2 = None 
    metrics_dir = args.metrics_dir
    if args.compare is not None:
        prefix2 = args.compare

    event_metrics = pd.read_csv(
        f"./{metrics_dir}/event_metrics_{prefix1}.csv", na_filter=True, parse_dates=["TimeStamp"]
    )
    event_rates = pd.read_csv(
        f"./{metrics_dir}/event_info_{prefix1}.csv", na_filter=True, parse_dates=["TimeStamp"]
    )
    node_info = pd.read_csv(
        f"./{metrics_dir}/node_info_{prefix1}.csv", na_filter=True, parse_dates=["TimeStamp"]
    )

    event_metrics = convert_ns_to_ms(event_metrics)
    print_event_delay_stats(event_metrics)
    plot_event_delay_stats(event_metrics, prefix1, trim_percent=0)
    plot_reqest_per_second_stats(event_rates, prefix1)

    # skip_time = 0
    # time_frame = -1
    # event_rates = trim_inital_x_seconds(event_rates, skip_time, time_frame)
    # event_metrics = trim_inital_x_seconds(event_metrics, skip_time, time_frame)
    all_metrics_exp1 = compute_stats(event_rates, node_info, event_metrics, prefix1)
    all_metrics_exp1 = plot_event_rate_per_second_stats(all_metrics_exp1, prefix1)

    if prefix2 is not None:
        event_metrics = pd.read_csv(
            f"./{metrics_dir}/event_metrics_{prefix2}.csv",
            na_filter=True,
            parse_dates=["TimeStamp"],
        )
        event_rates = pd.read_csv(
            f"./{metrics_dir}/event_info_{prefix2}.csv",
            na_filter=True,
            parse_dates=["TimeStamp"],
        )
        node_info = pd.read_csv(
            f"./{metrics_dir}/node_info_{prefix2}.csv",
            na_filter=True,
            parse_dates=["TimeStamp"],
        )
        event_metrics = convert_ns_to_ms(event_metrics)
        all_metrics_exp2 = compute_stats(event_rates, node_info, event_metrics, prefix2)

    plot_cdf(
        "ExecutionTime(ms)", all_metrics_exp1, all_metrics_exp2, prefix1, prefix2
    )

    plot_cdf(
        "TotalDelay(ms)", all_metrics_exp1, all_metrics_exp2, prefix1, prefix2
    )

    plot_cdf(
        "QueuedEvents",
        all_metrics_exp1,
        all_metrics_exp2,
        prefix1,
        prefix2,
        log_scale=True,
    )
