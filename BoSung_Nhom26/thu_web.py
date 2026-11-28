"""Nhom 26 - thu hieu nang va bao mat tren ung dung dang chay o http://localhost:8080
Chay: python thu_web.py
"""
import statistics
import time
import urllib.error
import urllib.request
from concurrent.futures import ThreadPoolExecutor

BASE = 'http://localhost:8080'
USERS, REQUESTS = 20, 500


def get(path):
    start = time.perf_counter()
    try:
        with urllib.request.urlopen(BASE + path, timeout=30) as r:
            code, body, headers = r.status, r.read(), r.headers
    except urllib.error.HTTPError as e:
        code, body, headers = e.code, e.read(), e.headers
    return code, (time.perf_counter() - start) * 1000, body.decode('utf-8', 'replace'), headers


for _ in range(10):
    get('/')

print(f'HIEU NANG ({USERS} luong dong thoi, {REQUESTS} yeu cau moi trang)')
for path in ('/', '/vets.html', '/owners?lastName=Davis', '/owners/1'):
    started = time.perf_counter()
    with ThreadPoolExecutor(USERS) as pool:
        results = list(pool.map(get, [path] * REQUESTS))
    total = time.perf_counter() - started
    times = sorted(r[1] for r in results)
    errors = sum(1 for r in results if r[0] != 200)
    print(f'  {path}: TB {statistics.mean(times):.0f} ms, p95 {times[int(len(times) * 0.95)]:.0f} ms, '
          f'{REQUESTS / total:.0f} yeu cau/giay, loi {errors}')

print('BAO MAT')
for path in ('/actuator', '/actuator/env', '/actuator/heapdump', '/oups'):
    code, _, body, _ = get(path)
    print(f'  {path}: HTTP {code}, {len(body)} ky tu')
headers = get('/')[3]
for name in ('X-Frame-Options', 'X-Content-Type-Options', 'Content-Security-Policy'):
    print(f'  header {name}: {headers.get(name, "KHONG CO")}')
code, _, page, _ = get('/owners/new')
print('  form them chu nuoi co token CSRF:', '_csrf' in page)

print('CSS')
code, _, css, _ = get('/resources/css/petclinic.css')
print(f'  petclinic.css: HTTP {code}, {len(css)} ky tu')
