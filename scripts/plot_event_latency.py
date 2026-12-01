import os
import argparse
import pandas as pd
import seaborn as sns
from constants import TOPOLOGY, FLOW_TUPLE

sns.set_theme()

if __name__ == "__main__":
    parser = argparse.ArgumentParser(
        prog="Latency line plot",
        description="Plot percentile delays as line plot",
    )

    parser.add_argument("-output_dir", default="./plots")
    parser.add_argument("-latency_data", default="./metrics/latency.csv")
    args = parser.parse_args()
    file: str = args.latency_data
    output_dir: str = args.output_dir
    if not os.path.exists(output_dir):
        os.makedirs(output_dir)

    df = pd.read_csv(file)

    for topo in TOPOLOGY:
        for flow in FLOW_TUPLE.values():
            mask = (df["Topology"] == topo) & (df["Flow Tuple"] == flow)
            df_view: pd.DataFrame = df.loc[mask]
            with sns.plotting_context(font_scale=4):
                g = sns.FacetGrid(
                    df_view,
                    col="Metric",
                    col_order=[
                        "ExecutionTime(s)",
                        "QueuingDelay(s)",
                        "TotalTime(s)",
                    ],
                    height=4.5,
                )
                g.map_dataframe(
                    sns.lineplot,
                    x="Input Rate(events per sec)",
                    y="StatisticValue",
                    hue="Approach",
                    style="Statistic",
                    palette=sns.color_palette("deep", 3),
                ).set(yscale="log", ylabel="Time(s)", xlabel="Events/sec")
                g.fig.subplots_adjust(bottom=0.3)
                g.add_legend()
                sns.move_legend(
                    g,
                    loc="lower center",
                    title=None,
                    frameon=False,
                    ncol=8,
                    bbox_to_anchor=(0.45, 0.1),
                )
                g.fig.suptitle(f"{topo} using flow tuple {flow}", y=0.09, size=16)
                g.figure.savefig(f"{output_dir}/stats_{topo}{flow}.png")
