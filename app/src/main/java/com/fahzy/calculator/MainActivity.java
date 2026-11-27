package com.fahzy.calculator;

import android.app.*;
import android.os.*;
import android.content.*;
import android.net.Uri;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.widget.*;
import android.database.Cursor;
import android.provider.OpenableColumns;

import javax.crypto.*;
import javax.crypto.spec.*;
import java.io.*;
import java.security.*;
import java.util.*;
import java.util.Locale;

public class MainActivity extends Activity {

    final int BG = 0xFF101018;
    final int PURPLE = 0xFF8B5CF6;
    final int WHITE = Color.WHITE;

    final int IMPORT = 10;
    final int EXPORT = 11;

    LinearLayout root;
    TextView display, expression;
    EditText pinField;

    String calculation = "";
    byte[] masterKey;

    File vaultDir;
    File pendingFile;

    android.content.SharedPreferences prefs;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);

        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);

        prefs = getSharedPreferences("vault", MODE_PRIVATE);

        vaultDir = new File(getFilesDir(), "videos");
        vaultDir.mkdirs();

        showCalculator();
    }

    void setup(String title) {
        root = new LinearLayout(this);
        root.setOrientation(1);
        root.setPadding(22,25,22,18);
        root.setBackgroundColor(BG);
        setContentView(root);

        TextView heading = new TextView(this);
        heading.setText(title);
        heading.setTextColor(PURPLE);
        heading.setTextSize(21);
        heading.setTypeface(null, Typeface.BOLD);

        root.addView(heading);
    }

    Button addButton(LinearLayout parent, String text) {
        Button b = new Button(this);
        b.setText(text);
        b.setTextColor(WHITE);
        b.setTextSize(17);
        b.setAllCaps(false);

        GradientDrawable shape = new GradientDrawable();
        shape.setColor(0xFF292438);
        shape.setCornerRadius(25);
        b.setBackground(shape);

        LinearLayout.LayoutParams lp =
            new LinearLayout.LayoutParams(0,-1,1);

        lp.setMargins(5,5,5,5);
        parent.addView(b,lp);

        return b;
    }

    // =========================
    // CALCULATOR
    // =========================

    void showCalculator() {
        masterKey = null;
        setup("FAHZY CALCULATOR");

        expression = new TextView(this);
        expression.setTextColor(0xFF999999);
        expression.setTextSize(23);
        expression.setGravity(Gravity.RIGHT | Gravity.CENTER_VERTICAL);
        root.addView(expression,new LinearLayout.LayoutParams(-1,0,1));

        display = new TextView(this);
        display.setText("0");
        display.setTextColor(WHITE);
        display.setTextSize(43);
        display.setGravity(Gravity.RIGHT | Gravity.CENTER_VERTICAL);
        display.setTypeface(null,Typeface.BOLD);
        root.addView(display,new LinearLayout.LayoutParams(-1,0,1));

        String[][] keys = {
            {"AC","DEL","%","÷"},
            {"7","8","9","×"},
            {"4","5","6","-"},
            {"1","2","3","+"},
            {"00","0",".","="}
        };

        LinearLayout keypad = new LinearLayout(this);
        keypad.setOrientation(1);
        root.addView(keypad,new LinearLayout.LayoutParams(-1,0,4));

        for (String[] row : keys) {
            LinearLayout line = new LinearLayout(this);
            keypad.addView(line,new LinearLayout.LayoutParams(-1,0,1));

            for (String key : row) {
                Button b = addButton(line,key);

                if (key.equals("=")) {
                    GradientDrawable d = new GradientDrawable();
                    d.setColor(PURPLE);
                    d.setCornerRadius(25);
                    b.setBackground(d);
                }

                b.setOnClickListener(v -> calculate(key));
            }
        }

        Button vault = new Button(this);
        vault.setText("🔒  PRIVATE VIDEO VAULT");
        vault.setTextColor(WHITE);
        vault.setTextSize(16);
        vault.setAllCaps(false);

        GradientDrawable shape = new GradientDrawable();
        shape.setColor(0xFF3A285B);
        shape.setCornerRadius(25);
        vault.setBackground(shape);

        root.addView(vault,new LinearLayout.LayoutParams(-1,65));
        vault.setOnClickListener(v -> showPin());
    }

    void calculate(String key) {
        try {
            if (key.equals("AC")) {
                calculation = "";
            } else if (key.equals("DEL")) {
                if (!calculation.isEmpty())
                    calculation = calculation.substring(
                        0,calculation.length()-1);
            } else if (key.equals("=")) {
                double answer = new Parser(calculation).parse();
                calculation = format(answer);
            } else if (key.equals("%")) {
                double answer = new Parser(calculation).parse()/100.0;
                calculation = format(answer);
            } else {
                if (calculation.length() < 40)
                    calculation += key;
            }

            expression.setText(calculation);
            display.setText(calculation.isEmpty() ? "0" : calculation);

        } catch (Exception e) {
            display.setText("Error");
        }
    }

    String format(double n) {
        if (!Double.isFinite(n))
            throw new ArithmeticException();

        if (n == Math.floor(n) && Math.abs(n)<1e15)
            return String.format(Locale.US,"%.0f",n);

        return String.format(Locale.US,"%.8f",n)
            .replaceAll("0+$","")
            .replaceAll("\\.$","");
    }

    static class Parser {
        String s;
        int p=0;

        Parser(String s) {
            this.s=s.replace("×","*").replace("÷","/");
        }

        double parse() {
            if (s.isEmpty()) throw new RuntimeException();
            double x=expression();
            if (p!=s.length()) throw new RuntimeException();
            return x;
        }

        double expression() {
            double x=term();
            while(p<s.length()) {
                char c=s.charAt(p);
                if(c=='+') {p++; x+=term();}
                else if(c=='-') {p++; x-=term();}
                else break;
            }
            return x;
        }

        double term() {
            double x=factor();
            while(p<s.length()) {
                char c=s.charAt(p);
                if(c=='*') {p++; x*=factor();}
                else if(c=='/') {
                    p++;
                    double d=factor();
                    if(d==0) throw new ArithmeticException();
                    x/=d;
                } else break;
            }
            return x;
        }

        double factor() {
            if(p<s.length() && s.charAt(p)=='-') {
                p++;
                return -factor();
            }

            int start=p;
            while(p<s.length() &&
                (Character.isDigit(s.charAt(p)) ||
                 s.charAt(p)=='.')) p++;

            if(start==p) throw new RuntimeException();

            return Double.parseDouble(s.substring(start,p));
        }
    }

    // =========================
    // PIN AND KEY MANAGEMENT
    // =========================

    void showPin() {
        setup("PRIVATE VIDEO VAULT");

        boolean exists=prefs.contains("wrapped");

        TextView info=new TextView(this);
        info.setText(exists
            ? "Masukkan PIN untuk membuka Vault."
            : "Buat PIN baru minimal 6 digit.");
        info.setTextColor(0xFFBBBBBB);
        info.setTextSize(15);
        info.setPadding(0,25,0,20);
        root.addView(info);

        pinField=new EditText(this);
        pinField.setHint("PIN 6 digit");
        pinField.setHintTextColor(0xFF777777);
        pinField.setTextColor(WHITE);
        pinField.setInputType(2);
        pinField.setSingleLine(true);
        root.addView(pinField);

        Button enter=new Button(this);
        enter.setText(exists?"BUKA VAULT":"BUAT VAULT");
        enter.setAllCaps(false);
        root.addView(enter);

        enter.setOnClickListener(v -> {
            String pin=pinField.getText().toString();

            if(pin.length()<6) {
                toast("PIN minimal 6 digit");
                return;
            }

            try {
                if(exists) unlock(pin);
                else initialize(pin);

                showVault();

            } catch(Exception e) {
                masterKey=null;
                toast("PIN salah atau data rusak");
            }
        });

        Button back=new Button(this);
        back.setText("KEMBALI");
        back.setAllCaps(false);
        root.addView(back);
        back.setOnClickListener(v -> showCalculator());
    }

    byte[] random(int size) {
        byte[] b=new byte[size];
        new SecureRandom().nextBytes(b);
        return b;
    }

    byte[] derive(String pin,byte[] salt) throws Exception {
        PBEKeySpec spec=new PBEKeySpec(
            pin.toCharArray(),salt,250000,256);

        try {
            return SecretKeyFactory
                .getInstance("PBKDF2WithHmacSHA256")
                .generateSecret(spec).getEncoded();
        } finally {
            spec.clearPassword();
        }
    }

    String encode(byte[] b) {
        return android.util.Base64.encodeToString(b,2);
    }

    byte[] decode(String s) {
        return android.util.Base64.decode(s,2);
    }

    void initialize(String pin) throws Exception {
        byte[] salt=random(16);
        byte[] key=derive(pin,salt);

        masterKey=random(32);
        byte[] nonce=random(12);

        Cipher c=Cipher.getInstance("AES/GCM/NoPadding");
        c.init(Cipher.ENCRYPT_MODE,
            new SecretKeySpec(key,"AES"),
            new GCMParameterSpec(128,nonce));

        byte[] wrapped=c.doFinal(masterKey);

        prefs.edit()
            .putString("salt",encode(salt))
            .putString("nonce",encode(nonce))
            .putString("wrapped",encode(wrapped))
            .commit();

        Arrays.fill(key,(byte)0);
    }

    void unlock(String pin) throws Exception {
        byte[] key=derive(pin,
            decode(prefs.getString("salt","")));

        try {
            Cipher c=Cipher.getInstance("AES/GCM/NoPadding");
            c.init(Cipher.DECRYPT_MODE,
                new SecretKeySpec(key,"AES"),
                new GCMParameterSpec(128,
                    decode(prefs.getString("nonce",""))));

            masterKey=c.doFinal(
                decode(prefs.getString("wrapped","")));
        } finally {
            Arrays.fill(key,(byte)0);
        }
    }

    // =========================
    // VIDEO VAULT
    // =========================

    void showVault() {
        if(masterKey==null) {
            showPin();
            return;
        }

        setup("PRIVATE VIDEOS");

        TextView subtitle=new TextView(this);
        subtitle.setText("AES-256-GCM encrypted storage");
        subtitle.setTextColor(0xFFAAAAAA);
        subtitle.setPadding(0,12,0,18);
        root.addView(subtitle);

        Button importButton=new Button(this);
        importButton.setText("+ IMPORT VIDEO");
        importButton.setAllCaps(false);
        root.addView(importButton);

        importButton.setOnClickListener(v -> {
            Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);
            i.setType("video/*");
            i.addCategory(Intent.CATEGORY_OPENABLE);
            startActivityForResult(i,IMPORT);
        });

        Button lock=new Button(this);
        lock.setText("KUNCI VAULT");
        lock.setAllCaps(false);
        root.addView(lock);

        lock.setOnClickListener(v -> {
            Arrays.fill(masterKey,(byte)0);
            masterKey=null;
            showCalculator();
        });

        TextView label=new TextView(this);
        label.setText("VIDEO TERSIMPAN");
        label.setTextColor(PURPLE);
        label.setPadding(0,20,0,10);
        root.addView(label);

        refreshVideos();
    }

    String originalName(Uri uri) {
        String name="video.mp4";

        try(Cursor c=getContentResolver().query(
            uri,null,null,null,null)) {

            if(c!=null && c.moveToFirst()) {
                int i=c.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if(i>=0) name=c.getString(i);
            }
        } catch(Exception ignored) {}

        return name.replaceAll("[^a-zA-Z0-9._ -]","_");
    }

    Cipher cipher(int mode,byte[] nonce) throws Exception {
        Cipher c=Cipher.getInstance("AES/GCM/NoPadding");
        c.init(mode,new SecretKeySpec(masterKey,"AES"),
            new GCMParameterSpec(128,nonce));
        return c;
    }

    void encryptVideo(Uri uri) throws Exception {
        String name=originalName(uri);
        byte[] nonce=random(12);

        File output=new File(vaultDir,
            UUID.randomUUID().toString()+".fv");

        InputStream input=getContentResolver()
            .openInputStream(uri);

        if(input==null) throw new IOException("Tidak bisa membaca video");

        try {
            FileOutputStream raw=new FileOutputStream(output);
            raw.write(nonce);

            CipherOutputStream encrypted=
                new CipherOutputStream(raw,cipher(
                    Cipher.ENCRYPT_MODE,nonce));

            DataOutputStream data=new DataOutputStream(encrypted);

            byte[] nameBytes=name.getBytes("UTF-8");
            data.writeInt(nameBytes.length);
            data.write(nameBytes);

            byte[] buffer=new byte[16384];
            int count;

            while((count=input.read(buffer))!=-1) {
                data.write(buffer,0,count);
            }

            data.close();
            input.close();

        } catch(Exception e) {
            input.close();
            output.delete();
            throw e;
        }
    }

    String getVideoName(File file) throws Exception {
        FileInputStream raw=new FileInputStream(file);

        byte[] nonce=new byte[12];
        if(raw.read(nonce)!=12) throw new IOException("File rusak");

        CipherInputStream decrypted=new CipherInputStream(
            raw,cipher(Cipher.DECRYPT_MODE,nonce));

        DataInputStream data=new DataInputStream(decrypted);

        int length=data.readInt();
        if(length<1 || length>1024)
            throw new IOException("Metadata tidak valid");

        byte[] name=new byte[length];
        data.readFully(name);

        String result=new String(name,"UTF-8");

        byte[] buffer=new byte[8192];
        while(data.read(buffer)!=-1) {}

        data.close();
        return result;
    }

    void exportVideo(File file,Uri uri) throws Exception {
        FileInputStream raw=new FileInputStream(file);

        byte[] nonce=new byte[12];
        if(raw.read(nonce)!=12) {
            raw.close();
            throw new IOException("File rusak");
        }

        CipherInputStream decrypted=new CipherInputStream(
            raw,cipher(Cipher.DECRYPT_MODE,nonce));

        DataInputStream data=new DataInputStream(decrypted);

        int length=data.readInt();
        if(length<1 || length>1024)
            throw new IOException("Metadata tidak valid");

        byte[] name=new byte[length];
        data.readFully(name);

        OutputStream out=getContentResolver()
            .openOutputStream(uri);

        if(out==null) throw new IOException("Gagal membuat file");

        try {
            byte[] buffer=new byte[16384];
            int count;

            while((count=data.read(buffer))!=-1)
                out.write(buffer,0,count);

            out.flush();
        } finally {
            out.close();
            data.close();
        }
    }

    void refreshVideos() {
        File[] videos=vaultDir.listFiles(
            (d,n)->n.endsWith(".fv"));

        if(videos==null || videos.length==0) {
            TextView empty=new TextView(this);
            empty.setText("Belum ada video tersimpan.");
            empty.setTextColor(0xFFAAAAAA);
            root.addView(empty);
            return;
        }

        for(File f:videos) {
            LinearLayout row=new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(0,8,0,8);

            TextView name=new TextView(this);
            name.setTextColor(WHITE);
            name.setText("🔒 "+f.getName().substring(0,8));
            row.addView(name,new LinearLayout.LayoutParams(0,-2,1));

            Button export=new Button(this);
            export.setText("Export");
            row.addView(export);

            Button delete=new Button(this);
            delete.setText("Hapus");
            row.addView(delete);

            root.addView(row);

            try {
                name.setText("🔒 "+getVideoName(f));
            } catch(Exception e) {
                name.setText("File rusak / tidak valid");
            }

            export.setOnClickListener(v -> {
                pendingFile=f;
                try {
                    String filename=getVideoName(f);
                    Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT);
                    i.setType("video/*");
                    i.addCategory(Intent.CATEGORY_OPENABLE);
                    i.putExtra(Intent.EXTRA_TITLE,filename);
                    startActivityForResult(i,EXPORT);
                } catch(Exception e) {
                    toast("File tidak bisa dibaca");
                }
            });

            delete.setOnClickListener(v -> {
                new AlertDialog.Builder(this)
                    .setMessage("Hapus video ini?")
                    .setNegativeButton("Batal",null)
                    .setPositiveButton("Hapus",(d,w)->{
                        f.delete();
                        showVault();
                    }).show();
            });
        }
    }

    // =========================
    // FILE PICKER
    // =========================

    @Override
    protected void onActivityResult(
        int request,int result,Intent data) {

        super.onActivityResult(request,result,data);

        if(result!=RESULT_OK || data==null) return;

        Uri uri=data.getData();

        try {
            if(request==IMPORT) {
                encryptVideo(uri);
                toast("Video berhasil dienkripsi!");
                showVault();
            }

            if(request==EXPORT && pendingFile!=null) {
                exportVideo(pendingFile,uri);
                toast("Video berhasil diekspor!");
            }

        } catch(Exception e) {
            toast("Gagal: "+e.getMessage());
        }
    }

    void toast(String text) {
        Toast.makeText(this,text,Toast.LENGTH_LONG).show();
    }

    @Override
    protected void onDestroy() {
        if(masterKey!=null) {
            Arrays.fill(masterKey,(byte)0);
            masterKey=null;
        }
        super.onDestroy();
    }
}
