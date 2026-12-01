import pandas as pd
import seaborn as sns
import matplotlib.pyplot as plt

sns.set_theme(font_scale=3)

data = [
    {
        "Topology": "Type 1\nK-10",
        "Approach": "Baseline",
        "Avg Time for flow rule\nrechability check (ms)": 56.09,
    },
    {
        "Topology": "Type 1\nK-10",
        "Approach": "HashKG",
        "Avg Time for flow rule\nrechability check (ms)": 1.27,
    },
    {
        "Topology": "Type 2\nK-10",
        "Approach": "Baseline",
        "Avg Time for flow rule\nrechability check (ms)": 740.25,
    },
    {
        "Topology": "Type 2\nK-10",
        "Approach": "HashKG",
        "Avg Time for flow rule\nrechability check (ms)": 3.48,
    },
    {
        "Topology": "Type 3\nK-10",
        "Approach": "Baseline",
        "Avg Time for flow rule\nrechability check (ms)": 1623.86,
    },
    {
        "Topology": "Type 3\nK-10",
        "Approach": "HashKG",
        "Avg Time for flow rule\nrechability check (ms)": 22.53,
    },
    {
        "Topology": "Type 1\nK-12",
        "Approach": "Baseline",
        "Avg Time for flow rule\nrechability check (ms)": 125.43,
    },
    {
        "Topology": "Type 1\nK-12",
        "Approach": "HashKG",
        "Avg Time for flow rule\nrechability check (ms)": 2.89,
    },
    {
        "Topology": "Type 2\nK-12",
        "Approach": "Baseline",
        "Avg Time for flow rule\nrechability check (ms)": 2073.22,
    },
    {
        "Topology": "Type 2\nK-12",
        "Approach": "HashKG",
        "Avg Time for flow rule\nrechability check (ms)": 4.21,
    },
    {
        "Topology": "Type 3\nK-12",
        "Approach": "Baseline",
        "Avg Time for flow rule\nrechability check (ms)": 5485.38,
    },
    {
        "Topology": "Type 3\nK-12",
        "Approach": "HashKG",
        "Avg Time for flow rule\nrechability check (ms)": 40.31,
    },
]

if __name__ == "__main__":
    df = pd.DataFrame(data)
    plt.figure(figsize=(30, 15))
    palette = sns.color_palette("deep", 3)
    del palette[1]

    plot = sns.barplot(
        df,
        x="Topology",
        y="Avg Time for flow rule\nrechability check (ms)",
        hue="Approach",
        hue_order=["HashKG", "Baseline"],
        palette=palette,
    )
    plot.set_yscale("log")
    for container in plot.containers:
        plot.bar_label(container)

    fig = plot.figure.get_figure()
    fig.savefig("./application.jpeg")
    print(df)
