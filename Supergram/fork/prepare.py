"""Build the Supergram overlay on the pinned Telegram Android checkout."""
from pathlib import Path
import json
import os
import re
import runpy
import shutil
import sys

VERSION = "0.21"
BASE_VERSION_CODE = 7494
SUPERGRAM_VERSION_CODE = 7495
base = Path(__file__).resolve().parent

root = Path(sys.argv[1]).resolve()
app_id = os.environ.get('SUPERGRAM_API_ID', '')
app_hash = os.environ.get('SUPERGRAM_API_HASH', '')
if not re.fullmatch(r'[1-9][0-9]*', app_id) or not re.fullmatch(r'[a-fA-F0-9]{32}', app_hash):
    raise SystemExit('Configure the Supergram application secrets before building')

properties = root / 'gradle.properties'
text = properties.read_text()
if not re.search(rf'^APP_VERSION_CODE={BASE_VERSION_CODE}$', text, flags=re.M):
    raise SystemExit('Use a clean checkout of the Telegram commit listed in README.md')
variables = root / 'TMessagesProj/src/main/java/org/telegram/messenger/BuildVars.java'
text = variables.read_text()
text, count_id = re.subn(r'public static int APP_ID\s*=\s*\d+;', 'public static int APP_ID = '+app_id+';', text)
text, count_hash = re.subn(r'public static String APP_HASH\s*=\s*"[^"]*";', 'public static String APP_HASH = "'+app_hash+'";', text)
assert count_id == count_hash == 1, 'Upstream application credentials definition changed'
for name in ['DEBUG_VERSION', 'LOGS_ENABLED', 'DEBUG_PRIVATE_VERSION', 'CHECK_UPDATES', 'SUPPORTS_PASSKEYS', 'SUPPORTS_FPNV']:
    text = re.sub(r'(public static boolean '+name+r'\s*=\s*)[^;]+;', r'\g<1>false;', text)
for name in ['SAFETYNET_KEY', 'GOOGLE_AUTH_CLIENT_ID', 'HUAWEI_APP_ID']:
    text = re.sub(r'(public static String '+name+r'\s*=\s*)"[^"]*";', r'\g<1>"";', text)
variables.write_text(text)

properties = root / 'gradle.properties'
text = properties.read_text()
text = re.sub(r'^APP_VERSION_CODE=.*$', f'APP_VERSION_CODE={SUPERGRAM_VERSION_CODE}', text, flags=re.M)
text = re.sub(r'^APP_PACKAGE=.*$', 'APP_PACKAGE=org.supergram.app', text, flags=re.M)
text = re.sub(r'^org.gradle.jvmargs=.*$', 'org.gradle.jvmargs=-Xmx4g -XX:MaxMetaspaceSize=1g -Dfile.encoding=UTF-8', text, flags=re.M)
text += '\norg.gradle.workers.max=1\norg.gradle.parallel=false\n'
properties.write_text(text)

app = root / 'TMessagesProj_App/build.gradle'
text = app.read_text().replace('applicationIdSuffix ".beta"', 'applicationIdSuffix ""')
# Keep the upstream version for protocol diagnostics; distinguish the distribution.
text = text.replace('versionName APP_VERSION_NAME', f'versionName APP_VERSION_NAME + "-Supergram-{VERSION}"')
app.write_text(text)

# Configure ABI filters before AGP 9 finalizes its DSL.
for module in (root / 'TMessagesProj', root / 'TMessagesProj_App'):
    gradle = module / 'build.gradle'
    script = gradle.read_text()
    script = re.sub(r'abiFilters "armeabi-v7a", "arm64-v8a", "x86", "x86_64"', 'abiFilters "arm64-v8a"', script)
    script = script.replace('defaultConfig {', 'defaultConfig {\n        ndk { abiFilters "arm64-v8a" }', 1)
    gradle.write_text(script)

# The bundled upstream Firebase configuration is a placeholder, not a push setup.
# Match our package so resource generation succeeds; no upstream OAuth client is used.
for config in root.glob('**/google-services.json'):
    data = json.loads(config.read_text())
    if data.get('client'):
        client = data['client'][0]
        client['client_info']['android_client_info']['package_name'] = 'org.supergram.app'
        client['oauth_client'] = []
        data['client'] = [client]
        config.write_text(json.dumps(data))

for strings in root.glob('TMessagesProj*/src/**/res/values*/strings.xml'):
    text = strings.read_text()
    text = re.sub(r'(<string\s+name="AppName(?:Beta)?"[^>]*>)[^<]*(</string>)', r'\g<1>Supergram\2', text)
    strings.write_text(text)

icon = base / 'assets/supergram_icon.png'
destination = root / 'TMessagesProj/src/main/res/drawable-nodpi/supergram_icon.png'
destination.parent.mkdir(parents=True, exist_ok=True)
shutil.copyfile(icon, destination)
for vector in (base / 'assets/ios').glob('*.xml'):
    target = root / 'TMessagesProj/src/main/res/drawable' / vector.name
    target.parent.mkdir(parents=True, exist_ok=True)
    shutil.copyfile(vector, target)
for manifest in (root / 'TMessagesProj/config').glob('**/AndroidManifest*.xml'):
    text = manifest.read_text()
    text = re.sub(r'android:(icon|roundIcon)="@mipmap/[^\"]+"', r'android:\1="@drawable/supergram_icon"', text)
    manifest.write_text(text)

cmake = root / 'TMessagesProj/jni/CMakeLists.txt'
text = cmake.read_text().replace('set(CMAKE_CXX_STANDARD 17)', '''set_property(GLOBAL PROPERTY JOB_POOLS compile_pool=2 link_pool=1)
set(CMAKE_JOB_POOL_COMPILE compile_pool)
set(CMAKE_JOB_POOL_LINK link_pool)
set(CMAKE_CXX_STANDARD 17)''', 1)
cmake.write_text(text)

java_root = root / 'TMessagesProj/src/main/java'
# The pinned interface overlay matches the older, equivalent getString spelling.
login = java_root / 'org/telegram/ui/LoginActivity.java'
title = 'titleView.setText(getString(activityMode == MODE_CHANGE_PHONE_NUMBER ? R.string.ChangePhoneNewNumber : R.string.YourNumber));'
source = login.read_text()
assert source.count(title) == 1, 'Check phone entry title'
login.write_text(source.replace(title, 'titleView.setText(activityMode == MODE_CHANGE_PHONE_NUMBER ? getString(R.string.ChangePhoneNewNumber) : getString(R.string.YourNumber));'))

shutil.copytree(base / 'src', java_root, dirs_exist_ok=True)
tests = root / 'TMessagesProj/src/test/java/org/telegram/messenger'
tests.mkdir(parents=True, exist_ok=True)
for test in sorted(base.glob('Supergram*Test.java')):
    shutil.copyfile(test, tests / test.name)
for script in ('features.py', 'python_engine.py', 'extras.py', 'offline_translation.py', 'glass.py', 'island.py', 'ios.py', 'interface.py', 'branding.py', 'media_guard.py', 'secret_trigger.py', 'round_effects.py'):
    runpy.run_path(str(base / script), run_name="__main__")
print(f'Prepared Supergram {VERSION} for ARM64')
