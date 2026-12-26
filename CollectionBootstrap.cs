using System;
using System.IO;
using System.IO.Compression;
using System.Diagnostics;
using System.Reflection;
using System.Security.Cryptography;
using System.Text;
using System.Windows.Forms;

class CollectionBootstrap {
    [STAThread] static void Main() {
        string dir=null;
        try {
            if (MessageBox.Show("Установить SP Mod Manager и открыть коллекцию модов? Запускайте только сборки от доверенных авторов.","SP Mod Manager",MessageBoxButtons.OKCancel,MessageBoxIcon.Question)!=DialogResult.OK) return;
            dir=Path.Combine(Path.GetTempPath(),"SPMM-"+Guid.NewGuid().ToString("N")); Directory.CreateDirectory(dir);
            string pack=Path.Combine(dir,"collection.spmm"), setup=Path.Combine(dir,"SPModManager-Setup.exe");
            using(var src=File.OpenRead(Assembly.GetExecutingAssembly().Location)) {
                if(src.Length<48) throw new Exception("Коллекция отсутствует.");
                src.Seek(-48,SeekOrigin.End); var r=new BinaryReader(src); if(Encoding.ASCII.GetString(r.ReadBytes(8))!="SPMMEXE2") throw new Exception("Неверный формат сборки.");
                long n=r.ReadInt64(); byte[] expected=r.ReadBytes(32);
                if(n<=0 || n>2147483648L || n>src.Length-48) throw new Exception("Некорректный размер сборки.");
                src.Seek(-48-n,SeekOrigin.End);
                using(var output=File.Create(pack)) using(var hash=SHA256.Create()) {
                    var buf=new byte[1048576]; long left=n;
                    while(left>0) { int got=src.Read(buf,0,(int)Math.Min(left,buf.Length)); if(got==0) throw new EndOfStreamException(); output.Write(buf,0,got); hash.TransformBlock(buf,0,got,buf,0); left-=got; }
                    hash.TransformFinalBlock(new byte[0],0,0);
                    if(!Equal(expected,hash.Hash)) throw new Exception("Контрольная сумма сборки не совпадает.");
                }
            }
            using(var z=ZipFile.OpenRead(pack)) {
                var entry=z.GetEntry("manager/SPModManager-Setup.exe");
                if(entry==null || entry.Length<=0 || entry.Length>268435456) throw new Exception("Установщик отсутствует или повреждён.");
                using(var input=entry.Open()) using(var output=File.Create(setup)) input.CopyTo(output);
            }
            using(var proc=Process.Start(new ProcessStartInfo(setup,"/SPMMCOLLECTION=\""+pack+"\""){UseShellExecute=true})) { if(proc!=null) proc.WaitForExit(); }
            // The installed manager may still be reading collection.spmm. Keep the temporary pack for this session.
        } catch(Exception e) { MessageBox.Show(e.Message,"SP Mod Manager",MessageBoxButtons.OK,MessageBoxIcon.Error); }
    }
    static bool Equal(byte[] a,byte[] b) { if(a.Length!=b.Length) return false; int diff=0; for(int i=0;i<a.Length;i++) diff|=a[i]^b[i]; return diff==0; }
}
