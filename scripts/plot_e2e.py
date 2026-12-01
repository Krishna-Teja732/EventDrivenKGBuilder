import argparse
import numpy as np
import pandas as pd
from constants import FLOW_TUPLE, TOPOLOGY
import seaborn as sns
import matplotlib.ticker as mtickers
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
        # "CreateForwardingDeviceEvent": "AddDevice",
        # "CreateHostEvent": "AddHost",
        # "CreateLinkEvent": "AddLink",
        "CreateFlowRuleEvent": "AddFlow",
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

    FIG_WIDTH = 3.5
    FIG_HEIGHT = 2.4  # increase for more vertical stretch
    N_COLS = 3
    facet_w = FIG_WIDTH / N_COLS
    ASPECT = facet_w / FIG_HEIGHT

    # Short panel titles so they fit in ~1.1 in
    titles = {
        "ExecutionTime(s)": "Execution(s)",
        "QueuingDelay(s)": "Queuing(s)",
        "TotalTime(s)": "Total(s)",
    }
    view["Metric"] = view["Metric"].map(titles).fillna(view["Metric"])

    rc = {
        "font.size": 7,
        "axes.titlesize": 8,
        "axes.labelsize": 8,
        "xtick.labelsize": 7,
        "ytick.labelsize": 7,
        "legend.fontsize": 7,
        "axes.linewidth": 0.6,
        "xtick.major.pad": 1,
        "ytick.major.pad": 1,
    }

    with sns.plotting_context("paper", rc=rc):
        g = sns.FacetGrid(
            view,
            col="Metric",
            col_order=["Execution(s)", "Queuing(s)", "Total(s)"],
            height=FIG_HEIGHT,
            aspect=ASPECT,
            sharey=False,
        ).set(yscale="log")
        g.map_dataframe(
            sns.boxplot,
            x="EventType",
            y="Time(s)",
            hue="Approach",
            order=list(ev_types.values()),
            showfliers=False,
            dodge=True,
            linewidth=0.6,
            width=0.8,
            palette=sns.color_palette("deep", 3),
        )
        g.set_titles(col_template="{col_name}")
        g.set_xlabels("")
        g.set_ylabels("")
        g.axes[0, 0].set_ylabel("Time (s)")

        for ax in g.axes.flat:
            ax.tick_params(axis="x", labelrotation=45, labelsize=7)

        g.add_legend()
        sns.move_legend(
            g,
            loc="lower center",
            title=None,
            frameon=False,
            ncol=3,
            bbox_to_anchor=(0.5, 0.0),
            columnspacing=1.0,
            handlelength=1.0,
        )
        g.fig.tight_layout(rect=(0, 0.08, 1, 1), w_pad=0.4)

        g.figure.savefig(
            f"./plots/evtype_{topo}{FLOW_TUPLE[flow]}.svg", bbox_inches="tight"
        )

        plt.close(g.figure)


def plot_cdf(evmet: pd.DataFrame, topo, flow):
    IEEE_FULL_WIDTH = 7.16
    N_PANELS = 3
    PANEL_W = IEEE_FULL_WIDTH / N_PANELS  # ~2.39 in per panel
    PANEL_H = 2.4

    TITLES = {
        "ExecutionTime(s)": "Execution",
        "QueuingDelay(s)": "QueuingDelay",
        "TotalTime(s)": "Total",
    }
    view = evmet.loc[
        :, ["ExecutionTime(s)", "QueuingDelay(s)", "TotalTime(s)", "Approach"]
    ]
    view = pd.melt(view, id_vars=["Approach"], var_name="Metric", value_name="Time(s)")

    rc = {
        "font.family": "serif",
        "font.size": 11,
        "axes.titlesize": 12,
        "axes.labelsize": 12,
        "xtick.labelsize": 11,
        "ytick.labelsize": 11,
        "legend.fontsize": 12,
        "lines.linewidth": 1.8,
        "svg.fonttype": "none",  # keep text as text in the SVG
    }

    with sns.plotting_context("paper", rc=rc), plt.rc_context(rc):
        g = sns.FacetGrid(
            view,
            col="Metric",
            col_order=list(TITLES),
            height=PANEL_H,
            aspect=PANEL_W / PANEL_H,
            hue="Approach",
            palette=sns.color_palette("deep", 3),
            sharex=False,  # each panel gets its own x-range
            sharey=True,
        ).set(xscale="log")

        g.map_dataframe(sns.ecdfplot, x="Time(s)")

        for ax, metric in zip(g.axes.flat, TITLES):
            ax.set_title(TITLES[metric])
            ax.set_xlabel("Time (s)")
            ax.grid(True, which="major", alpha=0.3, linewidth=0.5)
            ax.tick_params(length=3, pad=2)
            ax.xaxis.set_major_locator(mtickers.LogLocator(base=10, numticks=4))
        g.set_ylabels("CDF")
        g.set(ylim=(0, 1.02))

        # One-row legend under the plots
        g.add_legend(title=None)
        sns.move_legend(
            g,
            loc="lower center",
            bbox_to_anchor=(0.5, -0.02),
            ncol=3,
            title=None,
            frameon=False,
            handlelength=1.5,
            columnspacing=1.5,
        )

        g.fig.tight_layout(rect=(0, 0.1, 1, 1))  # leave room for the legend only
        g.figure.savefig(
            f"./plots/cdf_{topo}{FLOW_TUPLE[flow]}.svg",
            bbox_inches="tight",
        )

        plt.close(g.figure)


def init():
    parser = argparse.ArgumentParser(
        prog="Plot statistics",
        description="Plot stats for given experiment",
    )
    parser.add_argument("-metrics_dir", default="metrics")
    parser.add_argument("-plot_queue_stats", default=False)
    args = parser.parse_args()
    metrics_dir = args.metrics_dir
    plot_queue_stats = bool(args.plot_queue_stats)
    parser = argparse.ArgumentParser(
        prog="Plot statistics",
        description="Plot stats for given experiment",
    )

    return metrics_dir, plot_queue_stats


def compute_metrics_per_second(prefix, metrics_dir, event_metrics: pd.DataFrame):
    event_logs = pd.read_csv(
        f"./{metrics_dir}/event_info_{prefix}.csv",
        na_filter=True,
        parse_dates=["TimeStamp"],
    )

    return compute_stats_per_second(event_logs, event_metrics)


def load_event_metrics(prefix, metrics_dir):
    event_metrics = pd.read_csv(
        f"./{metrics_dir}/event_metrics_{prefix}.csv",
        na_filter=True,
        parse_dates=["TimeStamp"],
    )

    # print_event_delay_stats(event_metrics)
    event_metrics = convert_ns_to_s(event_metrics)

    return event_metrics


def plot_event_rate_per_second_stats(
    metrics_hashkg: pd.DataFrame,
    metrics_hashkg_star: pd.DataFrame,
    metrics_baseline: pd.DataFrame,
    prefix,
):
    systems = {
        "HashKG": metrics_hashkg,
        "HashKG*": metrics_hashkg_star,
        "BaselineKG": metrics_baseline,
    }
    colors = sns.color_palette("deep", 3)

    queued = pd.concat(
        {f"{name} Queued Events": df["QueuedEvents"] for name, df in systems.items()},
        axis=1,
    )
    throughput = pd.concat(
        {f"{name} Throughput": df["EventOutputRate"] for name, df in systems.items()},
        axis=1,
    )

    y_max = max(queued.max().max(), throughput.max().max()) * 1.05

    with plt.rc_context({"figure.figsize": (13, 6)}):
        plot = sns.lineplot(data=queued, palette=colors, dashes=False, linewidth=3)
        plot.set_xlabel("Time in seconds")
        plot.set_ylabel("Queued Events")
        plot.set_ylim(0, y_max)
        handles1, labels1 = plot.get_legend_handles_labels()
        plot.get_legend().remove()

        second_ax = plot.axes.twinx()
        subplt = sns.lineplot(
            data=throughput, ax=second_ax, palette=colors, dashes=False, linewidth=2
        )
        subplt.grid(False)
        subplt.set_ylabel("Event Throughput per second")
        subplt.set_ylim(0, y_max)
        for line in second_ax.lines:
            line.set_linestyle("--")

        handles2, labels2 = subplt.get_legend_handles_labels()
        subplt.legend(handles1 + handles2, labels1 + labels2, loc="upper right")

        plot.get_figure().savefig(
            f"./plots/{prefix}_event_rate_per_second.svg", bbox_inches="tight"
        )
        plt.clf()

    return metrics_hashkg


def combine_df(df1, df2, df3, df1_mod, df2_mod, df3_mod):
    df1["Approach"] = len(df1) * [df1_mod]
    df2["Approach"] = len(df2) * [df2_mod]
    df3["Approach"] = len(df3) * [df3_mod]
    return pd.concat([df1, df2, df3], axis=0)


if __name__ == "__main__":
    metrics_dir, plot_queue_stats = init()

    for t in TOPOLOGY:
        for f in FLOW_TUPLE:
            evmet1, evmet2, evmet3 = (
                load_event_metrics(f"{t}{f}_8000_id_with_skip", metrics_dir),
                load_event_metrics(f"{t}{f}_8000_id", metrics_dir),
                load_event_metrics(f"{t}{f}_8000_no_id", metrics_dir),
            )

            evmet = combine_df(evmet1, evmet2, evmet3, "HashKG", "HashKG*", "Baseline")

            plot_event_delay_stats(evmet, t, f)
            plot_cdf(evmet, t, f)

            if plot_queue_stats:
                all_evmet1 = compute_metrics_per_second(
                    f"{t}{f}_8000_id_with_skip", metrics_dir, evmet1
                )
                all_evmet2 = compute_metrics_per_second(
                    f"{t}{f}_8000_id", metrics_dir, evmet2
                )
                all_evmet3 = compute_metrics_per_second(
                    f"{t}{f}_8000_no_id", metrics_dir, evmet2
                )

                all_evmet = combine_df(
                    all_evmet1, all_evmet2, all_evmet3, "HashKG", "HashKG*", "Baseline"
                )

                plot_event_rate_per_second_stats(
                    all_evmet1, all_evmet2, all_evmet3, f"{t}{FLOW_TUPLE[f]}"
                )
