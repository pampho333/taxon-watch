import re, sqlite3
from pathlib import Path
source=(Path(__file__).parents[1]/'app/src/main/java/org/traveler/therawatch/Store.java').read_text()
def sqls(fragment):return re.findall(r'd\.execSQL\("([^"\\]*(?:\\.[^"\\]*)*)"\)',fragment)
initial=source.split('@Override public void onCreate(SQLiteDatabase d){',1)[1].split('createWatches(d);',1)[0]
migration=source.split('private void createWatches(SQLiteDatabase d){',1)[1].split('private void createCountry',1)[0]
db=sqlite3.connect(':memory:');db.execute('PRAGMA foreign_keys=ON')
for sql in sqls(initial):db.execute(sql)
db.execute('UPDATE state SET enabled=1,interval_min=30,started=1000,last_check=5000,baseline=1')
db.executemany('INSERT INTO observations(id,data,created,unread,notified) VALUES(?,?,?,?,?)',[(11,'{}',2000,1,0),(12,'{}',500,0,1)])
for sql in sqls(migration):db.execute(sql)
assert db.execute('SELECT taxon_id,name,started,last_check,baseline FROM watches').fetchone()==(47424,'Theraphosidae',1000,5000,1)
assert db.execute('SELECT enabled,interval_min FROM state').fetchone()==(1,30)
assert db.execute('SELECT unread,notified FROM observations WHERE id=11').fetchone()==(1,0)
assert db.execute('SELECT count(*) FROM observation_watches').fetchone()==(2,)
parent=db.execute('SELECT id FROM watches').fetchone()[0]
db.execute("INSERT INTO watches(taxon_id,name,rank,started) VALUES(87407,'Chilobrachys','genus',6000)")
child=db.execute('SELECT id FROM watches WHERE taxon_id=87407').fetchone()[0]
db.execute('INSERT INTO observation_watches VALUES(11,?)',(child,))
query='SELECT COUNT(*) FROM observations o WHERE unread=1 AND EXISTS(SELECT 1 FROM observation_watches m WHERE m.observation_id=o.id)'
assert db.execute(query).fetchone()[0]==1, 'overlapping family and genus must not duplicate alerts'
# A newly added watcher baseline must not silence a legitimate new observation for another watcher.
db.execute("INSERT INTO observations(id,data,created,alerted) VALUES(13,'{}',7000,0)")
db.execute('INSERT INTO observation_watches VALUES(13,?)',(child,))
assert db.execute('UPDATE observations SET unread=1,notified=0,alerted=1 WHERE id=? AND alerted=0',(13,)).rowcount==1
assert db.execute('UPDATE observations SET unread=1,notified=0,alerted=1 WHERE id=? AND alerted=0',(13,)).rowcount==0
# Removal deletes only memberships, while overlapping watches retain their records.
db.execute('DELETE FROM watches WHERE id=?',(parent,))
assert db.execute('SELECT COUNT(*) FROM observation_watches WHERE observation_id=11').fetchone()[0]==1
assert db.execute('SELECT COUNT(*) FROM observation_watches WHERE observation_id=12').fetchone()[0]==0
assert db.execute('SELECT COUNT(*) FROM observations').fetchone()[0]==3
# Removed/re-added taxon has a fresh key; stale in-flight results cannot relink it.
db.execute('DELETE FROM watches WHERE id=?',(child,))
db.execute("INSERT INTO watches(taxon_id,name,rank,started) VALUES(87407,'Chilobrachys','genus',9000)")
assert db.execute('SELECT id FROM watches').fetchone()[0]!=child
assert db.execute('SELECT id FROM watches WHERE id=?',(child,)).fetchone() is None
assert db.execute('UPDATE watches SET last_check=8000 WHERE id=? AND started=?',(child,6000)).rowcount==0
assert db.execute('PRAGMA foreign_key_check').fetchall()==[]
print('Passed: v1 data/settings migration, overlap deduplication, baseline promotion, removal scope, stale scan isolation, foreign keys.')

# v2 -> v3 retains selected taxa, existing visible records and all alert settings.
country_sql=sqls(source.split('private void createCountry(SQLiteDatabase d){',1)[1].split('private void createRecoveryColors',1)[0])
before_state=db.execute('SELECT enabled,interval_min,started,last_check,baseline FROM state').fetchone()
before_watches=db.execute('SELECT * FROM watches').fetchall()
for sql in country_sql:db.execute(sql)
assert db.execute('SELECT country_id,country_name,scope_revision FROM state').fetchone()==(0,'전 세계',0)
assert db.execute('SELECT enabled,interval_min,started,last_check,baseline FROM state').fetchone()==before_state
assert db.execute('SELECT * FROM watches').fetchall()==before_watches
# v3 -> v4 preserves cursors, existing colors/settings and notification state.
recovery_sql=sqls(source.split('private void createRecoveryColors(SQLiteDatabase d){',1)[1].split('@Override public void onUpgrade',1)[0])
before_v4=db.execute('SELECT * FROM watches').fetchall()
for sql in recovery_sql:db.execute(sql)
assert [row[:-1] for row in db.execute('SELECT * FROM watches')]==before_v4
assert db.execute('SELECT recovery_pending FROM state').fetchone()==(0,)
assert all(row[0]==0 for row in db.execute('SELECT color FROM watches'))
# Reuse the actual bound SQL from the application's country transaction.
change=source.split('public boolean setCountry(',1)[1].split('public boolean currentScope',1)[0]
statements=re.findall(r'd\.execSQL\("([^"\\]*(?:\\.[^"\\]*)*)"',change)
assert len(statements)==4
key=db.execute('SELECT id FROM watches').fetchone()[0]
db.execute('INSERT INTO observation_watches VALUES(11,?)',(key,))
db.execute("UPDATE watches SET last_check=8000,baseline=1,scan_since='2026-10-06',scan_start=8100,scan_above=13,error='old error'")
db.execute('UPDATE observations SET unread=1,notified=0 WHERE id=11')
for country_id,name,revision in [(6967,'태국',1),(6737,'일본',2),(0,'전 세계',3)]:
 for sql,args in zip(statements,[(country_id,name),(),(),(10000,)]):db.execute(sql,args)
 assert db.execute('SELECT country_id,country_name,scope_revision FROM state').fetchone()==(country_id,name,revision)
 assert db.execute('SELECT enabled,interval_min FROM state').fetchone()==(1,30)
 assert db.execute('SELECT COUNT(*) FROM observation_watches').fetchone()[0]==0
 assert db.execute('SELECT COUNT(*) FROM observations WHERE unread=1 OR notified=0').fetchone()[0]==0
 assert db.execute("SELECT started,last_check,baseline,scan_since,scan_start,scan_above,error FROM watches").fetchone()==(10000,0,0,'',0,0,'')
 # A previous request with the SAME timestamp must still not finish or error the new country.
 finish=source.split('public void finishWatch(',1)[1].split('public int insert',1)[0]
 finish_sql=re.search(r'execSQL\("([^"\\]+)"',finish).group(1)
 assert db.execute(finish_sql,(12000,key,10000,revision-1)).rowcount==0
 error=source.split('public void watchError(',1)[1].split('public void finishWatch',1)[0]
 error_sql=re.search(r'execSQL\("([^"\\]+)"',error).group(1)
 assert db.execute(error_sql,('stale error',key,10000,revision-1)).rowcount==0
 assert db.execute(finish_sql,(12000,key,10000,revision)).rowcount==1
 # Updated records can belong only to the new scope; the next switch clears them again.
 db.execute('INSERT INTO observation_watches VALUES(11,?)',(key,))
 assert db.execute(query).fetchone()[0]==0
assert db.execute('PRAGMA foreign_key_check').fetchall()==[]
# Fresh install follows both migrations with the same default global scope.
fresh=sqlite3.connect(':memory:')
for sql in sqls(initial)+sqls(migration)+country_sql+recovery_sql:fresh.execute(sql)
assert fresh.execute('SELECT country_id,country_name,scope_revision FROM state').fetchone()==(0,'전 세계',0)
print('Passed: v2→v3 settings/data preservation, fresh install, country/world switching, pending clearance, cursor reset, same-time stale finish/error rejection.')

# Recovery state never advances the successful cursor; stale country work cannot change it.
recovery=source.split('public void recovery(',1)[1].split('public void interval',1)[0]
recovery_stmt=re.search(r'execSQL\("([^"\\]+)"',recovery).group(1)
revision=db.execute('SELECT scope_revision FROM state').fetchone()[0]
last=db.execute('SELECT last_check FROM state').fetchone()[0]
watch_before=db.execute('SELECT last_check,scan_since,scan_start,scan_above FROM watches').fetchall()
assert db.execute(recovery_stmt,(1,revision-1)).rowcount==0
assert db.execute(recovery_stmt,(1,revision)).rowcount==1
assert db.execute('SELECT last_check,recovery_pending FROM state').fetchone()==(last,1)
assert db.execute('SELECT last_check,scan_since,scan_start,scan_above FROM watches').fetchall()==watch_before
# Country changes clear pending recovery but retain the selected color.
db.execute('UPDATE watches SET color=?',(0xff2676d9,))
for sql,args in zip(statements,[(6967,'Thailand'),(),(),(11000,)]):db.execute(sql,args)
assert db.execute('SELECT recovery_pending FROM state').fetchone()==(0,)
assert db.execute('SELECT color FROM watches').fetchone()==(0xff2676d9,)
db.execute('UPDATE state SET enabled=0')
assert db.execute(recovery_stmt,(1,revision+1)).rowcount==0
# Membership lookup supplies every matching watch without multiplying observation rows.
db.execute("INSERT INTO watches(taxon_id,name,rank,started) VALUES(47424,'Theraphosidae','family',11000)")
keys=[r[0] for r in db.execute('SELECT id FROM watches')]
for key in keys:db.execute('INSERT OR IGNORE INTO observation_watches VALUES(11,?)',(key,))
member_query=re.search(r'rawQuery\("(SELECT o.data,o.unread,[^"\\]+)"',source).group(1)
row=db.execute(member_query+'1=1 ORDER BY o.created DESC,o.id DESC LIMIT 500').fetchall()
assert len(row)==3
assert set(map(int,next(r[2] for r in row if r[2]).split(',')))==set(keys)
assert fresh.execute('SELECT recovery_pending FROM state').fetchone()==(0,)
assert fresh.execute('SELECT color FROM watches').fetchone()==(0,)
print('Passed: v3→v4 preservation, durable recovery and cursor retention, stale/paused recovery guards, color retention, overlapping feed memberships.')
