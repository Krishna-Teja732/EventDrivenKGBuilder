import json
import requests
import requests.adapters
import asyncio
import argparse
from time import sleep, time

adapter = requests.adapters.HTTPAdapter(pool_maxsize=1, pool_block=True)
url_base = "http://localhost:8080/ryu/openflow13"
session = requests.session()
session.mount("http://", adapter)


async def make_request(fun, args):
    fun(**args)


async def send_request(method: str, url: str, body: dict):
    global session
    match method:
        case "post":
            asyncio.create_task(make_request(session.post, {"url": url, "json": body}))
        case "delete":
            asyncio.create_task(
                make_request(session.delete, {"url": url, "json": body})
            )


def read_file(mod: str) -> list[dict]:
    with open(f"./events/events_{mod}.txt", "r") as file:
        result = file.readlines()
    formatted_requests = list()
    for val in result:
        sep_index1 = val.index(",")
        sep_index2 = val.find(",", sep_index1 + 1)
        record = [val[:sep_index1], val[sep_index1 + 1 : sep_index2], dict()]
        if sep_index2 != -1:
            record[2] = json.loads(val[sep_index2 + 1 :].rstrip("\n").replace("'", '"'))
        formatted_requests.append(tuple(record))
    return formatted_requests


def create_batch_req(arr: list[dict], rate_limit=1000) -> list[list[dict]]:
    cur_rate = 1
    start_ind, end_ind = 0, 1
    result = list()
    while start_ind < len(arr):
        result.append(arr[start_ind : min(end_ind, len(arr))])
        if cur_rate < rate_limit:
            cur_rate = min(cur_rate * 2, rate_limit)

        start_ind = end_ind
        end_ind = start_ind + cur_rate

    return result


def send_requests(batch_requests: list[list[dict]], requests_len: int, enable_rate_limit: bool):
    req_count = 0
    for batch in batch_requests:
        print(f"\rSending requests: {req_count}/{requests_len}", end="")
        start = time()
        for request in batch:
            asyncio.run(send_request(*request))
            req_count += 1
        end = time() - start
        offset = 1 - end
        if offset > 0 and enable_rate_limit:
            sleep(offset)

    print(f"\rSending requests: {req_count}/{requests_len}", end="")


def main(mod: str, rlim: int, enable_rate_limit: bool):
    requests = read_file(mod)
    batch_req = create_batch_req(read_file(mod), int(rlim))
    send_requests(batch_req, len(requests), enable_rate_limit)


if __name__ == "__main__":
    parser = argparse.ArgumentParser(
        prog="simulate_requests",
        description="Send requests in file to KG Builder",
    )

    parser.add_argument("requests_file")
    parser.add_argument("-rlim")
    args = parser.parse_args()

    mod = args.requests_file
    enable_rate_limit = False
    rate_limit = 1000
    if args.rlim is not None:
        rate_limit = args.rlim
        enable_rate_limit = True

    main(mod, rate_limit, enable_rate_limit)
