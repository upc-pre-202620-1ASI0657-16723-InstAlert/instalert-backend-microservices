"""Idempotent schema/user initialization. No migrations, destructive statements or secret logging."""
import os, ssl
import mysql.connector
SERVICES=("account","emergencies","incidents","communities")
def connection(user,password,database=None):
    secure=os.environ.get("MYSQL_VERIFY_TLS","true").lower()=="true"
    return mysql.connector.connect(host=os.environ["MYSQL_HOST"],user=user,password=password,database=database,connection_timeout=15,ssl_disabled=False,ssl_verify_cert=secure,ssl_verify_identity=secure,ssl_ca=ssl.get_default_verify_paths().cafile if secure else None)
def main():
    passwords={name:os.environ[name.upper()+"_DB_PASSWORD"] for name in SERVICES}
    if any(len(password)<16 for password in passwords.values()):raise ValueError("Use database passwords with at least 16 characters")
    with connection(os.environ["MYSQL_ADMIN_USER"],os.environ["MYSQL_ADMIN_PASSWORD"]) as db:
      with db.cursor() as cursor:
       for name in SERVICES:
        database="instalert_"+name;user=name+"_app"
        cursor.execute("CREATE DATABASE IF NOT EXISTS `"+database+"` CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci")
        cursor.execute("CREATE USER IF NOT EXISTS '"+user+"'@'%' IDENTIFIED BY %s",(passwords[name],))
        cursor.execute("ALTER USER '"+user+"'@'%' IDENTIFIED BY %s",(passwords[name],))
        cursor.execute("GRANT ALL PRIVILEGES ON `"+database+"`.* TO '"+user+"'@'%'")
        print("Initialized schema and scoped user:",name,flush=True)
      db.commit()
    # Enforce the intended shared-server isolation with the actual runtime users.
    for name in SERVICES:
      with connection(name+"_app",passwords[name],"instalert_"+name) as db:
       for other in SERVICES:
        if other==name:continue
        try:db.database="instalert_"+other
        except mysql.connector.Error as error:
         if error.errno!=1044:raise
        else:raise RuntimeError("A runtime user can access another service database")
    print("PASS: four databases initialized; cross-schema access denied",flush=True)
if __name__=="__main__":
    try:main()
    except Exception as failure:
      # Some driver exception messages can contain SQL; emit only the exception class.
      print("Initialization failed:",type(failure).__name__,"errno=",getattr(failure,"errno",None),"sqlstate=",getattr(failure,"sqlstate",None),flush=True)
      raise SystemExit(1)
