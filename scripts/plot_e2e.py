import argparse
import numpy as np
import pandas as pd
import seaborn as sns
import matplotlib.pyplot as plt

sns.set_theme()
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


def compute_stats_per_second(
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
        input_event = queued_events.loc[
            (queued_events["TimeStamp"] >= start) & (queued_events["TimeStamp"] < end)
        ]
        input_rate = input_event.shape[0]
        output_event = finished_events[
            (finished_events["TimeStamp"] >= start)
            & (finished_events["TimeStamp"] < end)
        ]
        output_event_rate = output_event.shape[0]
        node_ids = node_info.loc[
            (node_info["TimeStamp"] >= start) & (node_info["TimeStamp"] < end)
        ]["NodeID"].to_numpy()
        node_ids = set(np.unique(node_ids))
        if queue_size_history[-1] + input_rate - output_event_rate < 0:
            queue_size_history.append(0)
        else:
            queue_size_history.append(
                queue_size_history[-1] + input_rate - output_event_rate
            )
        metrics_per_second = event_metrics.loc[
            event_metrics["EventID"].isin(input_event["EventID"])
        ]
        t_delay, q_delay, process_delay = (
            metrics_per_second["TotalTime(s)"],
            metrics_per_second["QueuingDelay(s)"],
            metrics_per_second["ExecutionTime(s)"],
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
            np.reshape(np.arange(0, len(queue_size_history)), (-1, 1)),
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
            "Time(s)",
            "EventInputRate",
            "EventOutputRate",
            "QueuedEvents",
            "NewNodeRate",
            "TotalDelay(s)",
            "ExecutionTime(s)",
            "QueueingDelay(s)",
        ],
    )
    return all_metrics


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


def plot_event_delay_stats(
    event_metrics: pd.DataFrame,
    prefix,
):
    print("-------Plotting event processing delay statistics--------")
    ev_types = {
        "CreateFlowRuleEvent": "AddFlow",
        "CreateHostEvent": "DelHost",
        "CreateLinkEvent": "AddLink",
        "CreateSwitchEvent": "AddDevice",
        "DeleteFlowRuleEvent": "DelFlow",
    }
    event_metrics = event_metrics.replace({"EventType": ev_types})

    fig, ax = plt.subplots()
    ax.set_yscale("log")
    plot = sns.boxplot(
        data=event_metrics,
        x="EventType",
        y="TotalTime(s)",
        showfliers=False,
        hue="Approach",
    )
    plot.get_figure().savefig(f"./plots/{prefix}_event_total_delay.png")
    plt.clf()

    fig, ax = plt.subplots()
    ax.set_yscale("log")
    plot = sns.boxplot(
        data=event_metrics,
        x="EventType",
        y="QueuingDelay(s)",
        showfliers=False,
        hue="Approach",
    )
    plot.get_figure().savefig(f"./plots/{prefix}_event_queuing_delay.png")
    plt.clf()

    fig, ax = plt.subplots()
    ax.set_yscale("log")
    plot = sns.boxplot(
        data=event_metrics,
        x="EventType",
        y="ExecutionTime(s)",
        showfliers=False,
        hue="Approach",
    )
    plot.get_figure().savefig(f"./plots/{prefix}_event_execution_time.png")
    plt.clf()


def plot_reqest_per_second_stats(all_evmet: pd.DataFrame, prefix):
    rates = all_evmet.loc[all_evmet["EventInputRate"] != 0]
    plot = sns.histplot(data=rates, x="EventInputRate", hue="Approach")
    plot.get_figure().savefig(f"./plots/{prefix}_request_per_second.png")
    plt.clf()


def plot_event_rate_per_second_stats(all_metrics: pd.DataFrame, prefix):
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
    all_metrics_exp2: pd.DataFrame,
    prefix1: str,
    prefix2: str,
    log_scale: bool = False,
):
    sns.set_theme(rc={"figure.figsize": (16, 9)})
    sns.set(font_scale=2)

    quantity1 = all_metrics_exp1[metric_to_compare].to_numpy()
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

    fig, ax = plt.subplots()
    if log_scale:
        ax.set_xscale("log")
    plot = sns.ecdfplot(data)
    plot.set_xlabel(f"{metric_to_compare}")
    plot.set_ylabel("CDF")
    plot.get_figure().savefig(
        f"./plots/cdf_{metric_to_compare}_{prefix1}_vs_{prefix2}.png"
    )
    plt.clf()

    sns.set_theme(rc={"figure.figsize": (35, 7)})
    sns.set(font_scale=2)


def init():
    parser = argparse.ArgumentParser(
        prog="Plot statistics",
        description="Plot stats for given experiment",
    )
    parser.add_argument("exp1")
    parser.add_argument("exp2")
    parser.add_argument("approach1")
    parser.add_argument("approach2")
    parser.add_argument("-metrics_dir", default="metrics")
    parser.add_argument("-plot_stats", default=True)
    args = parser.parse_args()
    prefix1 = args.exp1
    prefix2 = args.exp2
    app1 = args.approach1
    app2 = args.approach2
    metrics_dir = args.metrics_dir
    plot_stats = bool(int(args.plot_stats))
    parser = argparse.ArgumentParser(
        prog="Plot statistics",
        description="Plot stats for given experiment",
    )

    return prefix1, prefix2, app1, app2, metrics_dir, plot_stats


def compute_metrics_helper(prefix, metrics_dir):
    event_metrics = pd.read_csv(
        f"./{metrics_dir}/event_metrics_{prefix}.csv",
        na_filter=True,
        parse_dates=["TimeStamp"],
    )
    event_logs = pd.read_csv(
        f"./{metrics_dir}/event_info_{prefix}.csv",
        na_filter=True,
        parse_dates=["TimeStamp"],
    )
    node_info = pd.read_csv(
        f"./{metrics_dir}/node_info_{prefix}.csv",
        na_filter=True,
        parse_dates=["TimeStamp"],
    )

    event_metrics = convert_ns_to_s(event_metrics)
    print_event_delay_stats(event_metrics)

    return (
        event_metrics,
        event_logs,
        node_info,
        compute_stats_per_second(event_logs, node_info, event_metrics, prefix),
    )


def combine_df(df1, df2, df1_mod, df2_mod):
    df1["Approach"] = len(df1) * [df1_mod]
    df2["Approach"] = len(df2) * [df2_mod]
    return pd.concat([df1, df2], axis=0)


if __name__ == "__main__":
    pre1, pre2, app1, app2, metrics_dir, plot_stats = init()

    evmet1, _, _, all_evmet1 = compute_metrics_helper(pre1, metrics_dir)
    evmet2, _, _, all_evmet2 = compute_metrics_helper(pre2, metrics_dir)

    evmet = combine_df(evmet1, evmet2, app1, app2)
    all_evmet = combine_df(all_evmet1, all_evmet2, app1, app2)

    if plot_stats:
        plot_event_delay_stats(evmet, f"{pre1}_{pre2}")
        plot_reqest_per_second_stats(all_evmet, f"{pre1}_{pre2}")

        for metric in ["ExecutionTime(s)", "TotalDelay(s)", "QueueingDelay(s)"]:
            plot_cdf(
                metric,
                all_evmet,
                all_evmet2,
                app1,
                app2,
            )
