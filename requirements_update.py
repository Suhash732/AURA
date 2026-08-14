import os
req_file = "backend/requirements.txt"
with open(req_file, "a") as f:
    f.write("\nfirebase-admin==6.5.0\n")
print("Updated requirements.txt")
