import os

root_dir = r"C:\Users\SUHASH\.gemini\antigravity\scratch\android\app\src\main\res"
os.chdir(root_dir)

# Create directories
os.makedirs("mipmap-anydpi-v26", exist_ok=True)
os.makedirs("drawable", exist_ok=True)
os.makedirs("values", exist_ok=True)

# 1. Colors
with open("values/colors.xml", "w") as f:
    f.write("""<?xml version="1.0" encoding="utf-8"?>
<resources>
    <color name="ic_launcher_background">#3D5AFE</color>
</resources>
""")

# 2. Vector Drawables for background and foreground
with open("drawable/ic_launcher_background.xml", "w") as f:
    f.write("""<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="108dp"
    android:height="108dp"
    android:viewportWidth="108"
    android:viewportHeight="108">
    <path
        android:fillColor="@color/ic_launcher_background"
        android:pathData="M0,0h108v108h-108z" />
</vector>
""")

with open("drawable/ic_launcher_foreground.xml", "w") as f:
    f.write("""<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="108dp"
    android:height="108dp"
    android:viewportWidth="108"
    android:viewportHeight="108">
    <path
        android:fillColor="#FFFFFF"
        android:pathData="M31.37,56.7c0,-2.33 1.95,-4.2 4.35,-4.2s4.35,1.87 4.35,4.2 -1.95,4.2 -4.35,4.2 -4.35,-1.87 -4.35,-4.2zM72.28,56.7c0,-2.33 1.95,-4.2 4.35,-4.2s4.35,1.87 4.35,4.2 -1.95,4.2 -4.35,4.2 -4.35,-1.87 -4.35,-4.2zM80.01,75.45c-2.3,4.24 -9.9,10.74 -26.01,10.74s-23.7,-6.49 -26.01,-10.74h52.02zM54,23.18C37.38,23.18 23.49,34.42 19.5,49.88l-6.73,7.63c-1.39,1.57 -0.44,4.02 1.66,4.02h4.55c1.46,15.11 14.19,26.96 29.83,26.96s28.37,-11.85 29.83,-26.96h5.71c2.1,0 3.05,-2.45 1.66,-4.02l-6.73,-7.63c-3.98,-15.46 -17.88,-26.7 -34.5,-26.7z" />
</vector>
""")

# 3. Mipmap adaptive icons
with open("mipmap-anydpi-v26/ic_launcher.xml", "w") as f:
    f.write("""<?xml version="1.0" encoding="utf-8"?>
<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
    <background android:drawable="@drawable/ic_launcher_background" />
    <foreground android:drawable="@drawable/ic_launcher_foreground" />
</adaptive-icon>
""")

with open("mipmap-anydpi-v26/ic_launcher_round.xml", "w") as f:
    f.write("""<?xml version="1.0" encoding="utf-8"?>
<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
    <background android:drawable="@drawable/ic_launcher_background" />
    <foreground android:drawable="@drawable/ic_launcher_foreground" />
</adaptive-icon>
""")

print("Android launcher icons created successfully.")
