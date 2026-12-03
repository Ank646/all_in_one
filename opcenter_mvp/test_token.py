"""
Generate token from username/password and test API connection.
"""
import base64
import json
import urllib.request
import ssl

def create_token(username: str, password: str, utc_offset: str = "08:00:00") -> str:
    """Create base64-encoded token for OpCenter API."""
    token_data = {
        "username": username,
        "password": {
            "isEncrypted": False,
            "Value": password
        },
        "UtcOffset": utc_offset
    }
    json_str = json.dumps(token_data, separators=(',', ':'))
    return base64.b64encode(json_str.encode()).decode()

# Generate token with provided credentials
username = "CamstarAdmin"
password = "!Training"
token = create_token(username, password)
print(f"Generated Token: {token}")
print(f"Token length: {len(token)}")

# Verify by decoding back
decoded = base64.b64decode(token).decode()
print(f"Decoded: {decoded}")

# Test API connection
import json as json_mod

api_url = "https://mkwvdmesws29.ent.ti.com/modeling/api/CDOs/Container"

print(f"\n--- Testing API Connection ---")
print(f"URL: {api_url}")

try:
    # Create request with token
    req = urllib.request.Request(api_url)
    req.add_header("Authorization", f"Bearer {token}")
    req.add_header("Content-Type", "application/json")

    # Create SSL context that doesn't verify (matching verify_ssl: false)
    ctx = ssl.create_default_context()
    ctx.check_hostname = False
    ctx.verify_mode = ssl.CERT_NONE

    with urllib.request.urlopen(req, context=ctx, timeout=30) as response:
        print(f"Status: {response.status}")
        print(f"Response: {response.read()[:500]}")
except urllib.error.HTTPError as e:
    print(f"HTTP Error: {e.code} - {e.reason}")
    print(f"Response body: {e.read()[:500] if hasattr(e, 'read') else 'N/A'}")
except urllib.error.URLError as e:
    print(f"URL Error: {e.reason}")
except Exception as e:
    print(f"Error: {type(e).__name__}: {e}")