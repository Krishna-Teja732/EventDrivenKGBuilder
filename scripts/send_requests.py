import json
import argparse
from time import monotonic, sleep
from multiprocessing import Lock, Process, Barrier, RawValue
from requests import session as create_session
from requests.adapters import HTTPAdapter


def find_dev_id_from_url(url: str, body: dict) -> int:
    start_ind = 33
    end_ind = url.find("/", start_ind)
    if end_ind == -1:
        end_ind = len(url)
    # all create/delete - switch/flow rule events
    if str.isdigit(url[start_ind]):
        return int(url[start_ind:end_ind])

    # all link and host events
    ev_type = url[start_ind:end_ind]
    if ev_type == "links":
        return body["src"]["dpid"]

    return body["port"]["dpid"]


def format_inp_line(val: str) -> tuple[int, tuple]:
    sep_index1 = val.index(",")
    sep_index2 = val.find(",", sep_index1 + 1)
    record = [val[:sep_index1], val[sep_index1 + 1 : sep_index2], dict()]
    if sep_index2 != -1:
        record[2] = json.loads(val[sep_index2 + 1 :].rstrip("\n").replace("'", '"'))
    dev_id = find_dev_id_from_url(record[1], record[2])
    return dev_id, tuple(record)


def read_file(mod: str) -> tuple[int, dict[int, list[tuple]]]:
    formatted_requests = dict()
    count = 0
    with open(f"./events/{mod}.txt", "r") as file:
        for line in file:
            count += 1
            dev_id, req_params = format_inp_line(line)
            if dev_id not in formatted_requests:
                formatted_requests[dev_id] = list()
            formatted_requests[dev_id].append(tuple(req_params))

    return count, formatted_requests


class RateLimiter:
    def __init__(self, enable_rate_limit: bool, rate: int, total_req: int):
        if rate <= 0 and enable_rate_limit:
            raise ValueError("Rate needs to be a positive value")

        self.interval = 1.0 / rate if enable_rate_limit else 0
        self.enable_rate_limit = enable_rate_limit
        self.total_req = total_req

        self.lock = Lock()
        self._next_slot = RawValue("d", 0.0)
        self.req_count = RawValue("i", 0)

    def acquire(self) -> None:
        with self.lock:
            self.req_count.value += 1
            count = self.req_count.value
            now = monotonic()
            slot = max(now, self._next_slot.value)
            self._next_slot.value = slot + self.interval

        if self.enable_rate_limit:
            delay = slot - now
            if delay > 0:
                sleep(delay)

        if count % 1000 == 0 or count == self.total_req:
            print(
                f"\rSending requests: {count}/{self.total_req}",
                end="",
            )


def send_requests(requests: list[tuple], ratelimiter: RateLimiter, start_barrier):
    with create_session() as session:
        adapter = HTTPAdapter(pool_maxsize=1, pool_block=True)
        session.mount("http://", adapter)
        start_barrier.wait()

        for method, url, body in requests:
            ratelimiter.acquire()
            session.request(method=method, url=url, json=body)


def main(mod: str, rlim: int, enable_rate_limit: bool):
    tot_req, requests_by_dev = read_file(mod)
    barrier = Barrier(len(requests_by_dev))
    ratelimiter = RateLimiter(enable_rate_limit, rlim, tot_req)
    req_processes: list = []

    print("Creating workers")
    for dev in requests_by_dev:
        p = Process(
            target=send_requests, args=(requests_by_dev[dev], ratelimiter, barrier)
        )
        p.start()
        req_processes.append(p)

    print("Waiting for workers to complete")
    for p in req_processes:
        p.join()


if __name__ == "__main__":
    parser = argparse.ArgumentParser(
        prog="simulate_requests",
        description="Send requests in file to KG Builder",
    )

    parser.add_argument("requests_file")
    parser.add_argument("-rlim", type=int)
    args = parser.parse_args()

    mod = args.requests_file
    enable_rate_limit = False
    rate_limit = 0
    if args.rlim is not None:
        rate_limit = args.rlim
        enable_rate_limit = True

    main(mod, rate_limit, enable_rate_limit)
