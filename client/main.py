from connection import ChatConnection

username = input("Username: ")
password = input("Password: ")

connection = ChatConnection("127.0.0.1", 1100, print)
account = {"username": username, "password": password}
print(connection.request("REGISTER", account))
print(connection.request("LOGIN", account))

while True:
    to = input("To: ")
    content = input("Message: ")
    print(connection.request("SEND_MESSAGE", {"to": to, "content": content}))