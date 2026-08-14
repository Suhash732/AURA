import os

base = "android/app/src/main/AndroidManifest.xml"

with open(base, "r") as f:
    content = f.read()

permissions = """
    <!-- Milestone 16 Device Capabilities -->
    <uses-permission android:name="android.permission.READ_CALENDAR" />
    <uses-permission android:name="android.permission.WRITE_CALENDAR" />
    <uses-permission android:name="android.permission.READ_CONTACTS" />
"""

if "android.permission.READ_CALENDAR" not in content:
    content = content.replace('<uses-permission android:name="android.permission.INTERNET" />', '<uses-permission android:name="android.permission.INTERNET" />\n' + permissions)
    with open(base, "w") as f:
        f.write(content)
    print("Updated AndroidManifest.xml")
else:
    print("Already updated")
