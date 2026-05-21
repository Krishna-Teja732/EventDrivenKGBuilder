import json
import argparse
from concurrent.futures import ProcessPoolExecutor
from requests import Session, session as create_session
from requests.adapters import HTTPAdapter
from time import sleep, time


def send_request(session: Session, method: str, url: str, body: dict):
    match method:
        case "post":
            session.post(url=url, json=body)
        case "delete":
            session.delete(url=url, json=body)


def read_file(mod: str) -> list[dict]:
    with open(f"./events/{mod}.txt", "r") as file:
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


def send_requests(
    batch_requests: list[list[dict]],
    requests_len: int,
    enable_rate_limit: bool,
    num_workers: int | None,
):
    # Sending 1000 rps was not feasible with a single process.
    # Create mulitple threads to send requests, this will not
    # maintain the order of events(HashKG will be inconsistent).
    with ProcessPoolExecutor(max_workers=num_workers) as executor:
        adapter = HTTPAdapter(pool_maxsize=1000, pool_block=True)
        session = create_session()
        session.mount("http://", adapter)

        req_count = 0
        for batch in batch_requests:
            print(f"\rSending requests: {req_count}/{requests_len}", end="")
            start = time()
            for request in batch:
                executor.submit(send_request, session, *request)
                req_count += 1
            end = time() - start
            offset = 1 - end
            if offset > 0 and enable_rate_limit:
                sleep(offset)
        print(f"\rSending requests: {req_count}/{requests_len}")

        start = time()
        while len(executor._pending_work_items) > 0:
            print(f"Pending items: {len(executor._pending_work_items)}", end="\r")
            sleep(1)

        print(f"\nTime spent to send pending items: {time() - start} s")
        session.close()


def main(mod: str, rlim: int, enable_rate_limit: bool, num_workers: int | None):
    requests = read_file(mod)
    batch_req = create_batch_req(read_file(mod), int(rlim))
    send_requests(batch_req, len(requests), enable_rate_limit, num_workers=num_workers)


if __name__ == "__main__":
    parser = argparse.ArgumentParser(
        prog="simulate_requests",
        description="Send requests in file to KG Builder",
    )

    parser.add_argument("requests_file")
    parser.add_argument("-rlim")
    parser.add_argument("-num_workers", default=1)
    args = parser.parse_args()

    mod = args.requests_file
    num_workers = int(args.num_workers) if args.num_workers is not None else None
    enable_rate_limit = False
    rate_limit = 1000
    if args.rlim is not None:
        rate_limit = args.rlim
        enable_rate_limit = True

    main(mod, rate_limit, enable_rate_limit, num_workers)
