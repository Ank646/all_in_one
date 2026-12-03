import base64
import json

token_data = {
    "username": "CamstarAdmin",
    "password": {
        "isEncrypted": False,
        "Value": "!Training"
    },
    "UtcOffset": "08:00:00"
}
json_str = json.dumps(token_data, separators=(',', ':'))
token = base64.b64encode(json_str.encode()).decode()
print(token)
