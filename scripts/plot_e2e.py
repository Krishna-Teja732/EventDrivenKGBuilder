import argparse
import numpy as np
import pandas as pd
from constants import FLOW_TUPLE, TOPOLOGY
import seaborn as sns
import matplotlib.pyplot as plt

plt.rcParams["svg.fonttype"] = "none"
sns.set_theme()
sns.set(font_scale=2)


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


def compute_stats_per_second(event_info: pd.DataFrame, event_metrics: pd.DataFrame):
    input_rate_per_second = [0]
    output_rate_per_second = [0]
    queue_size_history = [0]
    event_total_delay_per_sec = [0]
    event_q_delay_per_sec = [0]
    event_processing_delay_per_sec = [0]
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
        start = end
        end = start + pd.to_timedelta(1, unit="s")

    all_metrics = np.hstack(
        (
            np.reshape(np.arange(0, len(queue_size_history)), (-1, 1)),
            np.reshape(input_rate_per_second, (-1, 1)),
            np.reshape(output_rate_per_second, (-1, 1)),
            np.reshape(queue_size_history, (-1, 1)),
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
        "CreateForwardingDeviceEvent": "AddDevice",
        "CreateHostEvent": "AddHost",
        "CreateLinkEvent": "AddLink",
        "CreateFlowRuleEvent": "AddFlow",
        "DeleteFlowRuleEvent": "DelFlow",
    }
    event_metrics = event_metrics.replace({"EventType": ev_types})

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
            aspect=2,
            sharey=False,
        ).set(yscale="log")
        g.map_dataframe(
            sns.boxplot,
            x="EventType",
            y="Time(s)",
            hue="Approach",
            order=ev_types.values(),
            showfliers=False,
            dodge=True,
            palette=sns.color_palette("deep", 2),
        )
        g.set_titles(col_template="{col_name}")
        g.set_xlabels("")
        g.fig.subplots_adjust(bottom=0.3)
        g.add_legend()
        sns.move_legend(
            g,
            loc="lower center",
            title=None,
            frameon=False,
            ncol=2,
            bbox_to_anchor=(0.5, 0.1),
        )

        g.fig.suptitle(
            f"{topo} using flow tuple {FLOW_TUPLE[flow]} at 1000 ev/s", y=0.09, size=22
        )
        g.figure.savefig(f"./plots/evtype_{topo}{FLOW_TUPLE[flow]}.svg")
        plt.clf()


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
        g.set_titles(col_template="{col_name}")
        g.set_ylabels("CDF")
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
        g.figure.savefig(f"./plots/cdf_{topo}{FLOW_TUPLE[flow]}.svg")
        plt.clf()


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

    event_metrics = convert_ns_to_s(event_metrics)
    print_event_delay_stats(event_metrics)

    return (
        event_metrics,
        event_logs,
        compute_stats_per_second(event_logs, event_metrics),
    )


def plot_event_rate_per_second_stats(
    metrics_hashkg: pd.DataFrame, metrics_baseline: pd.DataFrame, prefix
):
    hash_kg_metrics = pd.DataFrame()
    hash_kg_metrics["HashKG Throughput"] = metrics_hashkg.loc[:, ["EventOutputRate"]]
    hash_kg_metrics["HashKG Queued Events"] = metrics_hashkg.loc[:, ["QueuedEvents"]]

    baseline_kg_metrics = pd.DataFrame()
    baseline_kg_metrics["BaselineKG Throughput"] = metrics_baseline.loc[
        :, ["EventOutputRate"]
    ]
    baseline_kg_metrics["BaselineKG Queued Events"] = metrics_baseline.loc[
        :, ["QueuedEvents"]
    ]

    with plt.rc_context({"figure.figsize": (30, 10)}):
        plot = sns.lineplot(data=hash_kg_metrics, palette=["b"])
        plot.set_xlabel("Time in seconds")
        plot.set_ylabel("Queued Events")
        # TODO: Set limit later based on all metrics
        # plot.set_ylim(0, 3700)
        handles1, labels1 = plot.get_legend_handles_labels()
        plot.get_legend().remove()
        second_ax = plot.axes.twinx()
        subplt = sns.lineplot(data=baseline_kg_metrics, ax=second_ax, palette=["r"])
        subplt.grid(False)
        subplt.set_ylabel("Event Throughput per second")
        # subplt.set_ylim(0, 3700)
        handles2, labels2 = subplt.get_legend_handles_labels()
        subplt.legend(handles1 + handles2, labels1 + labels2, loc="upper left")
        plot.get_figure().savefig(f"./plots/{prefix}_event_rate_per_second.svg")
        plt.clf()

    return metrics_hashkg


def combine_df(df1, df2, df1_mod, df2_mod):
    df1["Approach"] = len(df1) * [df1_mod]
    df2["Approach"] = len(df2) * [df2_mod]
    return pd.concat([df1, df2], axis=0)


if __name__ == "__main__":
    metrics_dir, plot_stats = init()

    for t in TOPOLOGY:
        for f in FLOW_TUPLE:
            evmet1, _, all_evmet1 = compute_metrics_helper(
                f"{t}{f}_1000_id", metrics_dir
            )
            evmet2, _, all_evmet2 = compute_metrics_helper(
                f"{t}{f}_1000_no_id", metrics_dir
            )

            evmet = combine_df(evmet1, evmet2, "HashKG", "Baseline")
            all_evmet = combine_df(all_evmet1, all_evmet2, "HashKG", "Baseline")

            if plot_stats:
                plot_event_delay_stats(evmet, t, f)
                plot_cdf(evmet, t, f)
                plot_event_rate_per_second_stats(
                    all_evmet1, all_evmet2, f"{t}{FLOW_TUPLE[f]}"
                )
