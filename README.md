# CJL

## Buat APK lewat GitHub
1. Buat repository baru di GitHub.
2. Ekstrak zip, lalu dari dalam folder CJL:
   git init && git add . && git commit -m "CJL awal"
   git branch -M main
   git remote add origin https://github.com/NAMAKAMU/CJL.git
   git push -u origin main
3. Buka tab Actions, tunggu "Buat APK" selesai, unduh CJL-apk.

## Jalankan di Linux (perlu JDK)
   ./cjl.sh run contoh/halo.cjl

## Perintah terminal
    cjl run <file>
    baypass install <nama>     (pakai di kode dengan: pakai <nama>)
    so server https://raw.githubusercontent.com/NAMAKAMU/CJL/main/market/
    so pull marketplace
    so pull <nama>
    so pos <folder>

## Kirim kreasi ke marketplace
Jalankan `so pos <folder>`, lalu di GitHub unggah file .cjl ke folder market/
dan tambahkan namanya di market/index.txt (kreator lain lewat Pull Request).
Di Linux: ./cjl.sh run contoh/halo.cjl

## Sintaks CJL
    kip@ nama              (opsional, paling awal)
    Func_():               (wajib)
    Send.get#<< "teks" <<#
    buat_x = Freeakpe-() .f
    Require! nama_fungsi(a, b): ... z:f
    (if x == 1: ... z:f    (elif ... z:f    (else: @ ... F. ... z:f
    buat_file = os.soviern("data.txt"@"r")   (r baca, x buat file, w belum)
    Nama variabel bebas: hwgsvja = Freeakpe-() .f
    os.soviern("sdcard/download/hei.txt"@"x") as file:
        file:("isi"@"w")
    file.close
    Send.get#<< $(nama)$ <<#
    Ray.tally[jeruk&apel&apasaja]:
        index'2':entah          (index mulai dari 0)
    Send.get#<< $(entah)$ <<#
    <net# = browser(https://contoh.com)>   (buka browser otomatis)
    <control@ << "http://localhost:8080" >> >   (membuat server localhost, port 1024 ke atas)
    snif_tamplates.(index.html)   (halaman untuk server, nama bebas)
    neuron(12@22@42@63*)   (12+22+42+6x3 = 94)
    light<jr = 15>   (hasil: cahaya 15)
