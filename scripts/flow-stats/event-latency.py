import pandas as pd
import seaborn as sns
import argparse
import matplotlib.pyplot as plt

sns.set_theme(rc={"figure.figsize": (15, 10)})
sns.set(font_scale=2)


if __name__ == "__main__":

    parser = argparse.ArgumentParser(
        prog="Latency line plot",
        description="Plot percentile delays as line plot",
    )

    parser.add_argument("exp_name")
    parser.add_argument("-pltname")
    args = parser.parse_args()

    prefix = args.exp_name
    pltname = args.pltname
    data = pd.read_csv(f"./data/latency/{prefix}.csv")
    data["Event Processing Time(milli sec)"] = data[
        "Event Processing Time(milli sec)"
    ].multiply(pow(10, -3))
    data = data.rename(
        columns={"Event Processing Time(milli sec)": "Event Processing Time(sec)"}
    )

    # g = sns.FacetGrid(data, col="Metric", hue="Approach", height=10, aspect=1)
    # g.map(sns.lineplot, "Input Rate(events per sec)", "Event Processing Time(sec)").set(
    #     yscale="log"
    # )
    # g.add_legend()
    # g.fig.subplots_adjust(top=0.9)
    # g.fig.suptitle("Flow match using (dst_mac)" if pltname is None else pltname)
    # g.figure.savefig(f"./plot/latency/{prefix}_latency.png")

    fig = sns.lineplot(
        data=data,
        x="Input Rate(events per sec)",
        y="Event Processing Time(sec)",
        hue="Approach",
        style="Metric",
    )
    fig.set_yscale("log")
    fig.figure.savefig(f"./plot/{prefix}_latency.png")
