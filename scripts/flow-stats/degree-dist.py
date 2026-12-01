import pandas as pd
import seaborn as sns
import numpy as np
import matplotlib.pyplot as plt

sns.set_theme(font_scale=2)


def get_data(files: list[str], trim_percent: float):
    counts = []
    max_len = 0
    for file in files:
        count = pd.read_csv(f"./data/indegree/{file}.csv")["inDegree"].to_numpy()
        counts.append(count)
        max_len = max(max_len, count.shape[0])

    for ind, count in enumerate(counts):
        fill_len = max_len - count.shape[0]

        # Normalised degree
        # count = count / count.shape[0]
        # print(np.average(count))

        # Removing top trim_percent% outliers
        count = count / count.shape[0]
        trim_size = int(np.floor(count.shape[0] * (trim_percent / 100)))
        if trim_size != 0:
            count = np.sort(count)[:-trim_size]

        # Fill for equal length
        counts[ind] = np.append(count, [np.nan] * fill_len)

    data = np.hstack(
        (
            np.reshape(counts[0], (-1, 1)),
            np.reshape(counts[1], (-1, 1)),
            np.reshape(counts[2], (-1, 1)),
        )
    )
    return pd.DataFrame(data, columns=files)


def get_data_temp(files: list[str], trim_percent: float, labelmap: dict[str, str]):
    counts = []
    max_len = 0
    for file in files:
        df = pd.read_csv(f"./data/indegree/{file}.csv")["inDegree"]
        count = df.to_numpy()
        print(file, np.max(df.to_numpy()), count.shape[0])
        deg_map = np.zeros((np.max(count) + 1,))
        for deg in count:
            deg_map[deg] += 1
        # Normalized degree
        deg_map = deg_map / count.shape[0]

        counts.append(deg_map)
        max_len = max(max_len, deg_map.shape[0])

    degree = []
    p_degree = []
    exp_name = []
    for ind, (count, label) in enumerate(zip(counts, list(labelmap.keys()))):
        degree.extend(np.arange(0, len(count)))
        p_degree.extend(count)
        exp_name.extend([labelmap[label]] * len(count))

    data = np.hstack(
        (
            np.reshape(degree, (-1, 1)),
            np.reshape(p_degree, (-1, 1)),
            np.reshape(exp_name, (-1, 1)),
        )
    )

    return pd.DataFrame(data, columns=["degree", f"p(degree)", "Flow Tuple"]).astype(
        {"degree": "float", "p(degree)": "float", "Flow Tuple": "str"}
    )


def plot(data, prefix):
    plt.figure(figsize=(10, 7))
    plot = sns.scatterplot(
        data, x="degree", y="p(degree)", hue="Flow Tuple", style="Flow Tuple", s=80
    )
    plot.set_xlabel("in-degree")
    plot.set_xscale("log")
    plot.set_yscale("log")
    plt.tight_layout()
    plot.get_figure().savefig(f"./plot/{prefix}_degree-dist.jpeg")


if __name__ == "__main__":
    prefix = "ktree10"
    trim_percent = 0
    files = [f"{prefix}ecmp", f"{prefix}ecmpv1", f"{prefix}ecmpv2"]
    types = {
        "(eth_dst)": "Type 1",
        "(in_port, eth_dst)": "Type 2",
        "(eth_src, eth_dst)": "Type 3",
    }

    data = get_data_temp(files, trim_percent, types)
    print(data)

    plot(data, prefix)
    plt.clf()

    prefix = "ktree12"
    trim_percent = 0
    files = [f"{prefix}ecmp", f"{prefix}ecmpv1", f"{prefix}ecmpv2"]

    data = get_data_temp(files, trim_percent, types)
    print(data)

    plot(data, prefix)
