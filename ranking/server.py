"""Super West public leaderboard. Run behind HTTPS, with a persistent SQLite file."""
import argparse
import json
import re
import sqlite3
import unicodedata
from contextlib import closing
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer

def leaderboard(db_path, result=None):
    with closing(sqlite3.connect(db_path, timeout=10)) as db, db:
        if result:
            db.execute('BEGIN IMMEDIATE')
        scores = dict(db.execute('SELECT name, score FROM scores'))
        if result:
            name, score = result
            if name not in scores or int(score) > int(scores[name]):
                scores[name] = score
                db.execute('INSERT OR REPLACE INTO scores VALUES (?, ?)', (name, score))
        ordered = sorted(scores, key=lambda name: (-int(scores[name]), name))
        if result:
            db.executemany('DELETE FROM scores WHERE name=?', ((n,) for n in ordered[10:]))
        return [{'name': name, 'score': scores[name]} for name in ordered[:10]]

class Handler(BaseHTTPRequestHandler):
    def respond(self, status, value=None):
        body = json.dumps(value, ensure_ascii=False).encode() if value is not None else b''
        self.send_response(status)
        self.send_header('Access-Control-Allow-Origin', self.server.origin)
        self.send_header('Access-Control-Allow-Methods', 'GET,POST,OPTIONS')
        self.send_header('Access-Control-Allow-Headers', 'Content-Type')
        self.send_header('Content-Type', 'application/json; charset=utf-8')
        self.send_header('Cache-Control', 'no-store')
        self.send_header('Content-Length', str(len(body)))
        self.end_headers()
        self.wfile.write(body)

    def do_OPTIONS(self):
        self.respond(204 if self.path == '/ranking' else 404)

    def do_GET(self):
        if self.path != '/ranking':
            return self.respond(404)
        self.respond(200, leaderboard(self.server.db_path))

    def do_POST(self):
        if self.path != '/ranking':
            return self.respond(404)
        if self.headers.get('Origin') != self.server.origin:
            return self.respond(403)
        if self.headers.get_content_type() != 'application/json':
            return self.respond(415)
        try:
            length = int(self.headers['Content-Length'])
            if not 0 < length <= 4096:
                return self.respond(413)
            row = json.loads(self.rfile.read(length))
            name = unicodedata.normalize('NFC', row['name'].strip()).upper()
            score = row['score']
            if not (1 <= len(name) <= 10 and all(c.isalnum() or c == ' ' for c in name)):
                return self.respond(400)
            if not isinstance(score, str) or not re.fullmatch(r'-?(?:0|[1-9][0-9]{0,2047})', score):
                return self.respond(400)
        except (ValueError, TypeError, AttributeError, KeyError):
            return self.respond(400)
        self.respond(200, leaderboard(self.server.db_path, (name, str(int(score)))))

if __name__ == '__main__':
    parser = argparse.ArgumentParser()
    parser.add_argument('--db', required=True)
    parser.add_argument('--port', type=int, default=8787)
    parser.add_argument('--origin', default='https://rogerioesandrade.github.io')
    args = parser.parse_args()
    with closing(sqlite3.connect(args.db)) as db, db:
        db.execute('CREATE TABLE IF NOT EXISTS scores(name TEXT PRIMARY KEY, score TEXT NOT NULL)')
    with ThreadingHTTPServer(('127.0.0.1', args.port), Handler) as server:
        server.origin, server.db_path = args.origin, args.db
        server.serve_forever()
