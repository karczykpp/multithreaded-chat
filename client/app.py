import queue

import customtkinter as ctk

from connection import ChatConnection

HOST = "127.0.0.1"
PORT = 1100


class ChatApp(ctk.CTk):
    def __init__(self):
        super().__init__()
        self.title("Chat")
        self.geometry("900x500")

        self.username = None
        self.events = queue.Queue()
        self.connection = ChatConnection(HOST, PORT, self.events.put)
        self.show_login()

    def show_login(self):
        self.login_frame = ctk.CTkFrame(self)
        self.login_frame.pack(pady=20, padx=20, fill="both", expand=True)

        self.entry_user = ctk.CTkEntry(self.login_frame, placeholder_text="Username", width=250)
        self.entry_user.pack(pady=(80, 10))
        self.entry_pass = ctk.CTkEntry(self.login_frame, placeholder_text="Password", show="*", width=250)
        self.entry_pass.pack(pady=10)

        ctk.CTkButton(self.login_frame, text="Log in", width=250, command=self.login).pack(pady=10)
        ctk.CTkButton(self.login_frame, text="Create account", width=250, command=self.register).pack(pady=10)

        self.label_status = ctk.CTkLabel(self.login_frame, text="")
        self.label_status.pack(pady=10)

    def account(self):
        return {"username": self.entry_user.get(), "password": self.entry_pass.get()}

    def register(self):
        answer = self.connection.request("REGISTER", self.account())
        if answer["type"] == "OK":
            self.label_status.configure(text="Account created, you can log in")
        else:
            self.label_status.configure(text=answer["payload"])

    def login(self):
        answer = self.connection.request("LOGIN", self.account())
        if answer["type"] == "OK":
            self.username = self.entry_user.get()
            self.label_status.configure(text="Logged in as " + self.username)
        else:
            self.label_status.configure(text=answer["payload"])


if __name__ == "__main__":
    ChatApp().mainloop()