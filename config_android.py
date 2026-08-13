import os

android_dir = r"C:\Users\SUHASH\.gemini\antigravity\scratch\android"

# 1. Modify AndroidManifest.xml
manifest_path = os.path.join(android_dir, "app/src/main/AndroidManifest.xml")
with open(manifest_path, "r") as f:
    manifest = f.read()

if '<uses-permission android:name="android.permission.INTERNET" />' not in manifest:
    manifest = manifest.replace(
        '<uses-permission android:name="com.android.alarm.permission.SET_ALARM" />',
        '<uses-permission android:name="com.android.alarm.permission.SET_ALARM" />\n    <uses-permission android:name="android.permission.INTERNET" />\n    <uses-permission android:name="android.permission.RECORD_AUDIO" />'
    )

if 'android:networkSecurityConfig="@xml/network_security_config"' not in manifest:
    manifest = manifest.replace(
        'android:allowBackup="true"',
        'android:allowBackup="true"\n        android:networkSecurityConfig="@xml/network_security_config"'
    )

with open(manifest_path, "w") as f:
    f.write(manifest)

# 2. Create network_security_config.xml
os.makedirs(os.path.join(android_dir, "app/src/main/res/xml"), exist_ok=True)
sec_config_path = os.path.join(android_dir, "app/src/main/res/xml/network_security_config.xml")
if not os.path.exists(sec_config_path):
    with open(sec_config_path, "w") as f:
        f.write('''<?xml version="1.0" encoding="utf-8"?>
<network-security-config>
    <domain-config cleartextTrafficPermitted="true">
        <domain includeSubdomains="true">10.0.2.2</domain>
        <domain includeSubdomains="true">localhost</domain>
    </domain-config>
</network-security-config>''')

# 3. Modify app/build.gradle.kts
gradle_path = os.path.join(android_dir, "app/build.gradle.kts")
with open(gradle_path, "r") as f:
    gradle = f.read()

deps = """    // Retrofit & Gson
    implementation("com.squareup.retrofit2:retrofit:2.11.0")
    implementation("com.squareup.retrofit2:converter-gson:2.11.0")
    
    // Lifecycle & ViewModel Compose
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.4")"""

if 'retrofit' not in gradle:
    gradle = gradle.replace(
        'implementation("androidx.compose.ui:ui-tooling-preview")',
        'implementation("androidx.compose.ui:ui-tooling-preview")\n' + deps
    )

with open(gradle_path, "w") as f:
    f.write(gradle)

print("Dependencies and Manifest configured.")
