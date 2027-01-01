"""Assert that the server prompt and private configuration names were not packaged."""
import sys,zipfile
from pathlib import Path
artifact=Path(sys.argv[1])
forbidden=[b'OPENAI_API_KEY',b'SUPABASE_SERVICE_ROLE_KEY',b'RAZORPAY_KEY_SECRET',b'You are Revenex AI, an intelligent, warm, precise AI assistant']
if 'release' in artifact.parts:
 forbidden += [b'127.0.0.1:54321',b'principal.fresh@revenex.test',b'revenex_acceptance']
with zipfile.ZipFile(artifact) as apk:
 for name in apk.namelist():
  data=apk.read(name)
  if any(marker in data for marker in forbidden):raise SystemExit('Server-only configuration unexpectedly packaged in '+name)
print('PASS APK server-prompt/private-configuration boundary')
