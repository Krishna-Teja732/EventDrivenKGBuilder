import argparse
import numpy as np
import pandas as pd
import seaborn as sns
import matplotlib.pyplot as plt

from extract_metrics import FLOW_TUPLE, TOPOLOGY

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


def plot_event_delay_stats(event_metrics: pd.DataFrame, topo, flow):
    print("-------Plotting event processing delay statistics--------")
    ev_types = {
        "CreateFlowRuleEvent": "AddFlow",
        "CreateHostEvent": "DelHost",
        "CreateLinkEvent": "AddLink",
        "CreateSwitchEvent": "AddDevice",
        "DeleteFlowRuleEvent": "DelFlow",
    }
    event_metrics = event_metrics.replace({"EventType": ev_types})

    event_metrics = event_metrics.loc[
        (event_metrics["EventType"] == "AddFlow")
        | (event_metrics["EventType"] == "DelFlow")
    ]

    view = pd.melt(
        event_metrics,
        id_vars=["Approach", "TimeStamp", "EventID", "EventType"],
        var_name="Metric",
        value_name="Time(s)",
    )

    with sns.plotting_context(font_scale=2):
        g = sns.FacetGrid(
            view,
            col="Metric",
            col_order=["ExecutionTime(s)", "QueuingDelay(s)", "TotalTime(s)"],
            height=7,
        ).set(yscale="log")
        g.map_dataframe(
            sns.boxplot,
            x="EventType",
            y="Time(s)",
            hue="Approach",
            showfliers=False,
            dodge=True,
            palette=sns.color_palette("deep", 2),
        )
        g.fig.subplots_adjust(bottom=0.3)
        g.add_legend()
        sns.move_legend(
            g,
            loc="lower center",
            title=None,
            frameon=False,
            ncol=2,
            bbox_to_anchor=(0.45, 0.1),
        )

        g.fig.suptitle(
            f"{topo} using flow tuple {FLOW_TUPLE[flow]} at 1000 ev/s", y=0.09, size=22
        )
        g.figure.savefig(f"./plots/evtype_{topo}{FLOW_TUPLE[flow]}.png")


def plot_cdf(evmet: pd.DataFrame, topo, flow):
    view = evmet.loc[
        :, ["ExecutionTime(s)", "QueuingDelay(s)", "TotalTime(s)", "Approach"]
    ]
    view = pd.melt(view, id_vars=["Approach"], var_name="Metric", value_name="Time(s)")

    with sns.plotting_context(font_scale=2):
        g = sns.FacetGrid(
            view,
            col="Metric",
            col_order=["ExecutionTime(s)", "QueuingDelay(s)", "TotalTime(s)"],
            height=7,
            hue="Approach",
        ).set(xscale="log")
        g.map_dataframe(sns.ecdfplot, x="Time(s)")
        g.fig.subplots_adjust(bottom=0.3)
        g.add_legend()
        sns.move_legend(
            g,
            loc="lower center",
            title=None,
            frameon=False,
            ncol=2,
            bbox_to_anchor=(0.45, 0.1),
        )

        g.fig.suptitle(
            f"{topo} using flow tuple {FLOW_TUPLE[flow]} at 1000 ev/s", y=0.09, size=22
        )
        g.figure.savefig(f"./plots/cdf_{topo}{FLOW_TUPLE[flow]}.png")


def init():
    parser = argparse.ArgumentParser(
        prog="Plot statistics",
        description="Plot stats for given experiment",
    )
    parser.add_argument("-metrics_dir", default="metrics")
    parser.add_argument("-plot_stats", default=True)
    args = parser.parse_args()
    metrics_dir = args.metrics_dir
    plot_stats = bool(int(args.plot_stats))
    parser = argparse.ArgumentParser(
        prog="Plot statistics",
        description="Plot stats for given experiment",
    )

    return metrics_dir, plot_stats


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
    metrics_dir, plot_stats = init()

    for t in TOPOLOGY:
        for f in FLOW_TUPLE:
            evmet1, _, _, all_evmet1 = compute_metrics_helper(
                f"{t}{f}_1000_id", metrics_dir
            )
            evmet2, _, _, all_evmet2 = compute_metrics_helper(
                f"{t}{f}_1000_no_id", metrics_dir
            )

            evmet = combine_df(evmet1, evmet2, "HashKG", "Baseline")
            # all_evmet = combine_df(all_evmet1, all_evmet2, app1, app2)

            if plot_stats:
                # plot_reqest_per_second_stats(all_evmet, f"{pre1}_{pre2}")
                plot_event_delay_stats(evmet, t, f)
                plot_cdf(evmet, t, f)


# def plot_reqest_per_second_stats(all_evmet: pd.DataFrame, prefix):
#     rates = all_evmet.loc[all_evmet["EventInputRate"] != 0]
#     plot = sns.histplot(data=rates, x="EventInputRate", hue="Approach")
#     plot.get_figure().savefig(f"./plots/{prefix}_request_per_second.png")
#     plt.clf()


# def plot_event_rate_per_second_stats(all_metrics: pd.DataFrame, prefix):
#     event_rates = all_metrics[["EventInputRate", "EventOutputRate"]]
#     queue_size_history = all_metrics[["QueuedEvents"]]
#     event_tdelay_per_second = all_metrics[["TotalDelay(ms)"]]
#     new_node_rate = all_metrics[["NewNodeRate"]]
#
#     plot = sns.lineplot(data=event_rates)
#     plot.grid(False)
#     plot.set_xlabel("Time in seconds")
#     plot.set_ylabel("Event Rate per second")
#     plot.legend(loc="upper left")
#     second_ax = plot.axes.twinx()
#     # second_ax.set_yscale("log")
#     subplt = sns.lineplot(data=queue_size_history, ax=second_ax, palette=["r"])
#     subplt.grid(False)
#     subplt.set_ylabel("Number of Queued Events")
#     plot.get_figure().savefig(f"./plots/{prefix}_event_rate_per_second.png")
#     plt.clf()
#
#     plot = sns.lineplot(data=event_tdelay_per_second)
#     plot.set_xlabel("Time in seconds")
#     plot.set_ylabel("Total delay in milli seconds")
#     plot.legend(loc="upper left")
#     second_ax = plot.axes.twinx()
#     # second_ax.set_yscale("log")
#     subplt = sns.lineplot(data=queue_size_history, ax=second_ax, palette=["r"])
#     subplt.grid(False)
#     subplt.set_ylabel("Number of Queued Events")
#     plot.get_figure().savefig(f"./plots/{prefix}_delay_vs_queue.png")
#     plt.clf()
#
#     plot = sns.lineplot(data=new_node_rate)
#     plot.set_xlabel("Time in seconds")
#     plot.set_ylabel("New Node Rate per second")
#     plot.legend(loc="upper left")
#     second_ax = plot.axes.twinx()
#     # second_ax.set_yscale("log")
#     subplt = sns.lineplot(data=event_tdelay_per_second, ax=second_ax, palette=["r"])
#     subplt.grid(False)
#     subplt.set_ylabel("Total Delay in milli seconds")
#     plot.get_figure().savefig(f"./plots/{prefix}_delay_vs_new_node_rate.png")
#     plt.clf()
#
#     return all_metrics
