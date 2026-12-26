"""Self-extracting collection envelope. The Windows bootstrap verifies the payload."""
import hashlib, os, shutil, struct, tempfile
from pathlib import Path
MAGIC=b'SPMMEXE2'

def make_bundle(stub, collection, output):
    stub,collection,output=map(Path,(stub,collection,output))
    if not stub.is_file(): raise ValueError('EXE-загрузчик коллекций отсутствует. Установите полную версию менеджера.')
    if output.resolve() in (stub.resolve(),collection.resolve()): raise ValueError('Неверный путь экспорта')
    output.parent.mkdir(parents=True,exist_ok=True)
    fd,tmp=tempfile.mkstemp(dir=output.parent,prefix='.spmm-')
    try:
        h=hashlib.sha256(); size=0
        with os.fdopen(fd,'wb') as out, stub.open('rb') as exe, collection.open('rb') as data:
            shutil.copyfileobj(exe,out)
            while chunk:=data.read(1024*1024): out.write(chunk); h.update(chunk); size+=len(chunk)
            out.write(MAGIC+struct.pack('<Q',size)+h.digest())
        os.replace(tmp,output)
    finally:
        if os.path.exists(tmp): os.unlink(tmp)
