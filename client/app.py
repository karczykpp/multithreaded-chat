import queue
from datetime import datetime

import customtkinter as ctk

from connection import ChatConnection

HOST = "127.0.0.1"
PORT = 1100


class ChatApp(ctk.CTk):
    def __init__(self):
        super().__init__()
        self.title("Chat")
        self.geometry("900x500")

        self.connection = None
        self.events = queue.Queue()
        self.show_login()
        self.check_events()


    def ask(self, type, payload=None):
        try:
            if self.connection is None:
                self.connection = ChatConnection(HOST, PORT, self.events.put)
            return self.connection.request(type, payload)
        except (OSError, queue.Empty):
            if self.connection is not None:
                self.connection.close()
            return {"type": "ERROR", "payload": "Cannot reach the server"}

    def check_events(self):
        while not self.events.empty():
            self.handle_event(self.events.get())
        self.after(100, self.check_events)

    def handle_event(self, event):
        if event["type"] == "DISCONNECTED":
            self.connection = None
            self.show_login("Connection lost, log in again")
        elif event["type"] == "USER_STATUS":
            user = event["payload"]
            self.users[user["username"]] = user["online"]
            self.draw_users()
        elif event["type"] == "NEW_MESSAGE":
            sender = event["payload"]["from"]
            if sender == self.friend:
                self.load_messages()
            else:
                self.unread.add(sender)
                self.draw_users()


    def clear_window(self):
        for widget in self.winfo_children():
            widget.destroy()

    def show_login(self, status=""):
        self.clear_window()
        self.username = None
        self.friend = None
        self.users = {}
        self.unread = set()

        login_frame = ctk.CTkFrame(self)
        login_frame.pack(pady=20, padx=20, fill="both", expand=True)

        self.entry_user = ctk.CTkEntry(login_frame, placeholder_text="Username", width=250)
        self.entry_user.pack(pady=(80, 10))
        self.entry_pass = ctk.CTkEntry(login_frame, placeholder_text="Password", show="*", width=250)
        self.entry_pass.pack(pady=10)
        self.entry_pass.bind("<Return>", lambda event: self.login())

        ctk.CTkButton(login_frame, text="Log in", width=250, command=self.login).pack(pady=10)
        ctk.CTkButton(login_frame, text="Create account", width=250, command=self.register).pack(pady=10)

        self.label_status = ctk.CTkLabel(login_frame, text=status)
        self.label_status.pack(pady=10)

    def account(self):
        return {"username": self.entry_user.get(), "password": self.entry_pass.get()}

    def register(self):
        answer = self.ask("REGISTER", self.account())
        if answer["type"] == "OK":
            self.label_status.configure(text="Account created, you can log in")
        else:
            self.label_status.configure(text=answer["payload"])

    def login(self):
        answer = self.ask("LOGIN", self.account())
        if answer["type"] == "OK":
            self.username = self.entry_user.get()
            self.show_chat()
        else:
            self.label_status.configure(text=answer["payload"])


    def show_chat(self):
        self.clear_window()

        self.users_frame = ctk.CTkScrollableFrame(self, width=200, label_text=self.username)
        self.users_frame.pack(side="left", fill="y", padx=(20, 10), pady=20)

        chat_frame = ctk.CTkFrame(self, fg_color="transparent")
        chat_frame.pack(side="left", fill="both", expand=True, padx=(10, 20), pady=20)

        self.label_friend = ctk.CTkLabel(chat_frame, text="Choose a person from the list")
        self.label_friend.pack(anchor="w")

        send_frame = ctk.CTkFrame(chat_frame, fg_color="transparent")
        send_frame.pack(side="bottom", fill="x")
        self.entry_message = ctk.CTkEntry(send_frame, placeholder_text="Write a message...")
        self.entry_message.pack(side="left", fill="x", expand=True, padx=(0, 10))
        self.entry_message.bind("<Return>", lambda event: self.send_message())
        ctk.CTkButton(send_frame, text="Send", width=80, command=self.send_message).pack(side="right")

        self.text_messages = ctk.CTkTextbox(chat_frame, state="disabled", wrap="word")
        self.text_messages.pack(fill="both", expand=True, pady=10)

        self.load_users()

    def load_users(self):
        answer = self.ask("GET_USERS")
        if answer["type"] == "OK":
            for user in answer["payload"]:
                self.users[user["username"]] = user["online"]
            self.draw_users()

    def draw_users(self):
        for widget in self.users_frame.winfo_children():
            widget.destroy()

        for name, online in sorted(self.users.items()):
            text = ("● " if online else "○ ") + name
            if name in self.unread:
                text += " (new)"
            ctk.CTkButton(
                self.users_frame,
                text=text,
                anchor="w",
                fg_color=("gray75", "gray30") if name == self.friend else "transparent",
                hover_color=("gray80", "gray25"),
                text_color=("#1e8449", "#2cc985") if online else ("gray40", "gray60"),
                command=lambda friend=name: self.open_conversation(friend),
            ).pack(fill="x", pady=1)

    def open_conversation(self, friend):
        self.friend = friend
        self.unread.discard(friend)
        self.label_friend.configure(text="Conversation with " + friend)
        self.draw_users()
        self.load_messages()
        self.entry_message.focus()

    def load_messages(self):
        answer = self.ask("GET_MESSAGES", {"with": self.friend})
        if answer["type"] == "OK":
            lines = [self.format_message(message) for message in answer["payload"]]
            self.show_text("\n".join(lines))
        else:
            self.label_friend.configure(text=answer["payload"])

    def format_message(self, message):
        sent_at = datetime.fromisoformat(message["sentAt"]).astimezone()
        sender = "You" if message["from"] == self.username else message["from"]
        return f"[{sent_at:%d.%m %H:%M}] {sender}: {message['content']}"

    def show_text(self, text):
        self.text_messages.configure(state="normal")
        self.text_messages.delete("1.0", "end")
        self.text_messages.insert("end", text)
        self.text_messages.configure(state="disabled")
        self.text_messages.see("end")

    def send_message(self):
        content = self.entry_message.get()
        if self.friend is None or not content.strip():
            return
        answer = self.ask("SEND_MESSAGE", {"to": self.friend, "content": content})
        if answer["type"] == "OK":
            self.entry_message.delete(0, "end")
            self.load_messages()
        else:
            self.label_friend.configure(text=answer["payload"])


if __name__ == "__main__":
    ChatApp().mainloop()
