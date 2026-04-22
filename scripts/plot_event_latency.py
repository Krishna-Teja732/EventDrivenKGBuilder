import os
import argparse
from matplotlib import style
import pandas as pd
import seaborn as sns
from extract_metrics import TOPOLOGY, FLOW_TUPLE, METRICS

sns.set_theme()

if __name__ == "__main__":
    parser = argparse.ArgumentParser(
        prog="Latency line plot",
        description="Plot percentile delays as line plot",
    )

    parser.add_argument("-output_dir", default="./plots/latency")
    parser.add_argument("-latency_data", default="./metrics/latency.csv")
    parser.add_argument("-plot_type", default="cond")
    args = parser.parse_args()
    file: str = args.latency_data
    output_dir: str = args.output_dir
    plot_type: str = args.plot_type
    if plot_type not in ["cond", "exp"]:
        print("-plot_type can have one of the following vaules: {cond, exp}")
        exit(1)
    if not os.path.exists(output_dir):
        os.makedirs(output_dir)

    df = pd.read_csv(file)

    for topo in TOPOLOGY:
        for flow in FLOW_TUPLE.values():
            mask = (df["Topology"] == topo) & (df["Flow Tuple"] == flow)
            df_view: pd.DataFrame = df.loc[mask]
            if plot_type == "exp":
                with sns.plotting_context(font_scale=2):
                    g = sns.FacetGrid(
                        df_view,
                        col="Statistic",
                        row="Metric",
                        aspect=1.5,
                    )
                    g.map_dataframe(
                        sns.lineplot,
                        x="Input Rate(events per sec)",
                        y="StatisticValue",
                        hue="Approach",
                    ).set(yscale="log")
                    g.fig.subplots_adjust(bottom=0.15)
                    g.add_legend()
                    sns.move_legend(
                        g,
                        loc="lower center",
                        title=None,
                        frameon=False,
                        ncol=2,
                        bbox_to_anchor=(0.5, 0.05),
                    )
                    g.set(ylim=(1e-5, 1e3))
                    g.fig.suptitle(f"{topo} using flow tuple {flow}", y=0.05, size=16)
                    g.figure.savefig(f"{output_dir}/{topo}{flow}.png")
            else:
                with sns.plotting_context(font_scale=4):
                    g = sns.FacetGrid(df_view, col="Metric", height=4.5)
                    g.map_dataframe(
                        sns.lineplot,
                        x="Input Rate(events per sec)",
                        y="StatisticValue",
                        hue="Approach",
                        style="Statistic",
                    ).set(yscale="log")
                    g.fig.subplots_adjust(bottom=0.3)
                    g.add_legend()
                    sns.move_legend(
                        g,
                        loc="lower center",
                        title=None,
                        frameon=False,
                        ncol=7,
                        bbox_to_anchor=(0.45, 0.1),
                    )
                    g.set(ylim=(1e-5, 1e3))
                    g.fig.suptitle(f"{topo} using flow tuple {flow}", y=0.09, size=16)
                    g.figure.savefig(f"{output_dir}/{topo}{flow}.png")
