"""App Store / iPhone icon (1024 px, no transparency), the same art as the Android one.

Run from the repo root:  python3 tools/ios/icon.py
"""
import os, sys

ART = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'art')
sys.path.insert(0, ART)
import store

out = os.path.join(store.ROOT, 'ios', 'data', 'Images.xcassets', 'AppIcon.appiconset', 'icon-1024.png')
store.composition(1024).convert('RGB').save(out)
print(out)
