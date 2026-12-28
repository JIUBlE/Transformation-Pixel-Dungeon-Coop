#!/usr/bin/env python3
"""Non-destructive acceptance test: opens two cooperative trial client sockets in one test room."""
import argparse
import json
import socket
import ssl


class Client:
    def __init__(self, host, port, ca):
        raw = socket.create_connection((host, port), timeout=5)
        context = ssl.create_default_context(cafile=ca)
        try:
            self.socket = context.wrap_socket(raw, server_hostname=host)
        except BaseException:
            raw.close()
            raise
        self.socket.settimeout(5)
        self.reader = self.socket.makefile("rb")

    def send(self, command_type, **kw):
        self.socket.sendall((json.dumps({"type": command_type, **kw})+"\n").encode())

    def receive(self, kind):
        for _ in range(32):
            raw = self.reader.readline(8193)
            if not raw or len(raw) > 8192:
                raise RuntimeError("Invalid or closed frame")
            value = json.loads(raw)
            if value["type"] == "error":
                raise RuntimeError(value["code"])
            if value["type"] == kind:
                return value
        raise RuntimeError("Expected "+kind)

    def close(self):
        self.reader.close()
        self.socket.close()


def run(host, port, ca):
    def sync(a,b):
        x,y=a.receive("state"),b.receive("state")
        if x!=y: raise RuntimeError("Different room states")
        return x

    a=Client(host,port,ca)
    b=None
    try:
        a.send("create",protocol=1,name="部署验证甲")
        welcome=a.receive("welcome"); a.receive("state")
        b=Client(host,port,ca)
        b.send("join",protocol=1,code=welcome["code"],name="部署验证乙")
        b.receive("welcome");sync(a,b)
        a.send("ready",ready=True);sync(a,b)
        b.send("ready",ready=True);state=sync(a,b)
        if state["phase"]!="playing": raise RuntimeError("Did not start")
        a.send("act",revision=state["revision"],action="cell",x=2,y=1)
        state=sync(a,b)
        if state["players"][0]["x"]!=2 or state["turn"]!=1: raise RuntimeError("Move not synchronized")
        b.send("wait_once");sync(a,b)
        state=sync(a,b)
        if state["turn"]!=0: raise RuntimeError("Personal wait did not resolve")
        print("PASS: verified TLS, create/join, start, synchronized action, personal wait")
    finally:
        if b is not None:b.close()
        a.close()


if __name__=="__main__":
    p=argparse.ArgumentParser(description=__doc__)
    p.add_argument("--host",default="127.0.0.1")
    p.add_argument("--port",default=27182,type=int)
    p.add_argument("--ca",required=True,help="Trusted server certificate (public cert only)")
    args=p.parse_args()
    run(args.host,args.port,args.ca)
