import json
import socket
import queue
import threading

EVENTS = {"NEW_MESSAGE", "USER_STATUS"}

class ChatConnection:
    def __init__(self, host, port, on_event):
        self.sock = socket.create_connection((host, port))
        self.reader = self.sock.makefile("r", encoding="utf-8")
        self.on_event = on_event
        self.answers = queue.Queue()
        threading.Thread(target=self.listen, daemon=True).start()

    def send(self, type, payload=None):
        request = json.dumps({"type": type, "payload": payload})
        self.sock.sendall(request.encode("utf-8") + b"\n")

    def receive(self):
        line = self.reader.readline()
        if not line:
            raise ConnectionError("Connection closed by server")
        return json.loads(line)

    def listen(self):
        try:
            while True:
                message = self.receive()
                if message["type"] in EVENTS:
                    self.on_event(message)
                else:
                    self.answers.put(message)
        except (OSError, ValueError):
            self.on_event({"type": "DISCONNECTED"})

    def request(self, type, payload=None):
        self.send(type, payload)
        return self.answers.get(timeout=5)

    def close(self):
        try:
            self.sock.shutdown(socket.SHUT_RDWR)
        except OSError:
            pass
        self.sock.close()
