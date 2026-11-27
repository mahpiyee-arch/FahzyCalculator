package com.fahzy.calculator;

import android.app.*;
import android.os.*;
import android.content.*;
import android.net.Uri;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;
import android.database.Cursor;
import android.provider.OpenableColumns;

import javax.crypto.*;
import javax.crypto.spec.*;
import java.io.*;
import java.security.*;
import java.security.spec.*;
import java.util.*;
import java.util.Locale;

public class MainActivity extends Activity {

    LinearLayout root;
    EditText pinInput;
    TextView status;
    byte[] masterKey;
    final int BG = 0xFF101018;
    final int PURPLE = 0xFF8B5CF6;
    final int PICK = 1, EXPORT = 2;
    File vaultDir;
    File[] files;

    android.content.SharedPreferences prefs;

    @Override
    public void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);

        prefs = getSharedPreferences("vault", 0);
        vaultDir = new File(getFilesDir(), "secure_vault");
        vaultDir.mkdirs();

        showPin();
    }

    void base(String title) {
        root = new LinearLayout(this);
        root.setOrientation(1);
        root.setPadding(24,30,24,20);
        root.setBackgroundColor(BG);
        setContentView(root);

        TextView heading = new TextView(this);
        heading.setText(title);
        heading.setTextColor(PURPLE);
        heading.setTextSize(23);
        heading.setTypeface(null, Typeface.BOLD);
        root.addView(heading);
    }

    void showPin() {
        base("FAHZY VAULT");

        boolean initialized = prefs.contains("wrapped");

        TextView info = new TextView(this);
        info.setText(initialized
            ? "Masukkan PIN untuk membuka penyimpanan."
            : "Buat PIN 6 digit untuk mengamankan file.");
        info.setTextColor(Color.LTGRAY);
        info.setTextSize(15);
        info.setPadding(0,25,0,20);
        root.addView(info);

        pinInput = new EditText(this);
        pinInput.setHint("PIN 6 digit");
        pinInput.setHintTextColor(0xFF777777);
        pinInput.setTextColor(Color.WHITE);
        pinInput.setInputType(2);
        pinInput.setSingleLine(true);
        root.addView(pinInput);

        Button enter = button(initialized ? "BUKA VAULT" : "BUAT VAULT");
        enter.setOnClickListener(v -> {
            String pin = pinInput.getText().toString();
            if (pin.length() < 6) {
                toast("PIN minimal 6 digit");
                return;
            }
            try {
                if (initialized) unlock(pin);
                else initialize(pin);
                showVault();
            } catch (Exception e) {
                masterKey = null;
                toast("PIN salah atau data Vault bermasalah");
            }
        });
    }

    void initialize(String pin) throws Exception {
        byte[] salt = random(16);
        byte[] key = derive(pin, salt);
        masterKey = random(32);
        byte[] nonce = random(12);

        Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
        c.init(Cipher.ENCRYPT_MODE,
            new SecretKeySpec(key,"AES"),
            new GCMParameterSpec(128,nonce));

        byte[] wrapped = c.doFinal(masterKey);

        prefs.edit()
            .putString("salt", enc(salt))
            .putString("nonce", enc(nonce))
            .putString("wrapped", enc(wrapped))
            .apply();
    }

    void unlock(String pin) throws Exception {
        byte[] key = derive(pin, dec(prefs.getString("salt","")));
        Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
        c.init(Cipher.DECRYPT_MODE,
            new SecretKeySpec(key,"AES"),
            new GCMParameterSpec(128,
                dec(prefs.getString("nonce",""))));

        masterKey = c.doFinal(
            dec(prefs.getString("wrapped","")));
    }

    byte[] derive(String pin, byte[] salt) throws Exception {
        PBEKeySpec spec = new PBEKeySpec(
            pin.toCharArray(), salt, 250000, 256);
        return SecretKeyFactory.getInstance(
            "PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
    }

    byte[] random(int n) {
        byte[] b = new byte[n];
        new SecureRandom().nextBytes(b);
        return b;
    }

    String enc(byte[] b) {
        return android.util.Base64.encodeToString(b, 2);
    }

    byte[] dec(String s) {
        return android.util.Base64.decode(s,2);
    }

    void showVault() {
        if (masterKey == null) {
            showPin();
            return;
        }

        base("PRIVATE VAULT");

        TextView subtitle = new TextView(this);
        subtitle.setText("File terenkripsi • Penyimpanan lokal");
        subtitle.setTextColor(0xFFAAAAAA);
        subtitle.setPadding(0,10,0,20);
        root.addView(subtitle);

        Button add = button("+ IMPORT FILE");
        add.setOnClickListener(v -> {
            Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            i.setType("*/*");
            i.addCategory(Intent.CATEGORY_OPENABLE);
            startActivityForResult(i,PICK);
        });

        Button lock = button("KUNCI VAULT");
        lock.setOnClickListener(v -> {
            masterKey = null;
            showPin();
        });

        TextView label = new TextView(this);
        label.setText("FILE TERSIMPAN");
        label.setTextColor(PURPLE);
        label.setPadding(0,25,0,10);
        root.addView(label);

        refreshFiles();
    }

    Button button(String text) {
        Button b = new Button(this);
        b.setText(text);
        b.setTextColor(Color.WHITE);
        b.setAllCaps(false);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xFF292438);
        bg.setCornerRadius(22);
        b.setBackground(bg);
        LinearLayout.LayoutParams lp =
            new LinearLayout.LayoutParams(-1,-2);
        lp.setMargins(0,7,0,7);
        root.addView(b,lp);
        return b;
    }

    void refreshFiles() {
        files = vaultDir.listFiles((d,n) -> n.endsWith(".vault"));
        if (files == null) files = new File[0];

        for (File f : files) {
            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(10,10,10,10);

            TextView name = new TextView(this);
            name.setText("🔒 " + f.getName().substring(0,8));
            name.setTextColor(Color.WHITE);
            name.setTextSize(15);
            row.addView(name,new LinearLayout.LayoutParams(0,-2,1));

            Button export = new Button(this);
            export.setText("Export");
            row.addView(export);

            Button delete = new Button(this);
            delete.setText("Hapus");
            row.addView(delete);

            root.addView(row);

            export.setOnClickListener(v -> {
                pendingFile = f;
                Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT);
                i.setType("*/*");
                i.addCategory(Intent.CATEGORY_OPENABLE);
                i.putExtra(Intent.EXTRA_TITLE,
                    f.getName().replace(".vault",".bin"));
                startActivityForResult(i,EXPORT);
            });

            delete.setOnClickListener(v -> {
                new AlertDialog.Builder(this)
                    .setMessage("Hapus file ini?")
                    .setNegativeButton("Batal",null)
                    .setPositiveButton("Hapus",(d,w) -> {
                        f.delete();
                        showVault();
                    }).show();
            });
        }

        if (files.length == 0) {
            TextView empty = new TextView(this);
            empty.setText("Belum ada file tersimpan.");
            empty.setTextColor(0xFF999999);
            root.addView(empty);
        }
    }

    File pendingFile;

    String getName(Uri uri) {
        String name = "file.bin";
        try (Cursor c = getContentResolver()
                .query(uri,null,null,null,null)) {
            if (c != null && c.moveToFirst()) {
                int i = c.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (i >= 0) name = c.getString(i);
            }
        } catch (Exception ignored) {}
        return name.replaceAll("[^a-zA-Z0-9._-]","_");
    }

    byte[] readFile(Uri uri) throws Exception {
        InputStream in = getContentResolver().openInputStream(uri);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) != -1) {
            if (out.size() + n > 50 * 1024 * 1024)
                throw new Exception("File maksimal 50 MB");
            out.write(buf,0,n);
        }
        in.close();
        return out.toByteArray();
    }

    byte[] encrypt(byte[] data) throws Exception {
        byte[] nonce = random(12);
        Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
        c.init(Cipher.ENCRYPT_MODE,
            new SecretKeySpec(masterKey,"AES"),
            new GCMParameterSpec(128,nonce));

        byte[] encrypted = c.doFinal(data);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.write(nonce);
        out.write(encrypted);
        return out.toByteArray();
    }

    byte[] decrypt(File file) throws Exception {
        byte[] all = new byte[(int)file.length()];
        FileInputStream in = new FileInputStream(file);
        int offset = 0, n;
        while (offset < all.length &&
            (n = in.read(all,offset,all.length-offset)) > 0)
            offset += n;
        in.close();

        if (offset != all.length || all.length < 28)
            throw new Exception("File rusak");

        byte[] nonce = Arrays.copyOfRange(all,0,12);
        byte[] encrypted = Arrays.copyOfRange(all,12,all.length);

        Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
        c.init(Cipher.DECRYPT_MODE,
            new SecretKeySpec(masterKey,"AES"),
            new GCMParameterSpec(128,nonce));

        return c.doFinal(encrypted);
    }

    @Override
    protected void onActivityResult(int request, int resultCode, Intent data) {
        super.onActivityResult(request,resultCode,data);
        if (resultCode != RESULT_OK || data == null) return;

        try {
            Uri uri = data.getData();

            if (request == PICK) {
                byte[] content = readFile(uri);
                byte[] encrypted = encrypt(content);

                String id = UUID.randomUUID().toString();
                File output = new File(vaultDir,id+".vault");

                FileOutputStream out = new FileOutputStream(output);
                out.write(encrypted);
                out.close();

                toast("File berhasil dienkripsi!");
                showVault();
            }

            if (request == EXPORT && pendingFile != null) {
                byte[] content = decrypt(pendingFile);
                OutputStream out =
                    getContentResolver().openOutputStream(uri);
                out.write(content);
                out.close();
                toast("File berhasil diekspor!");
            }
        } catch (Exception e) {
            toast("Gagal: " + e.getMessage());
        }
    }

    void toast(String s) {
        Toast.makeText(this,s,Toast.LENGTH_LONG).show();
    }

    @Override
    protected void onDestroy() {
        if (masterKey != null)
            Arrays.fill(masterKey,(byte)0);
        super.onDestroy();
    }
}
