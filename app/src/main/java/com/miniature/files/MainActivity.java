package com.miniature.files;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.Settings;
import android.webkit.MimeTypeMap;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.content.FileProvider;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class MainActivity extends Activity {

    private static final String ACTION_COPY = "COPY";
    private static final String ACTION_MOVE = "MOVE";
    private static final String DEFAULT_ROOT_PATH = Environment.getExternalStorageDirectory().getAbsolutePath();

    private TextView textCurrentPath;
    private ListView listFiles;
    private TextView textEmpty;
    private Button buttonUp;
    private Button buttonHome;
    private Button buttonPaste;

    private File currentDirectory;
    private File clipboardFile = null;
    private String clipboardAction = null;
    private boolean permissionRequested = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        textCurrentPath = findViewById(R.id.text_current_path);
        listFiles = findViewById(R.id.list_files);
        textEmpty = findViewById(R.id.text_empty);
        buttonUp = findViewById(R.id.button_up);
        buttonHome = findViewById(R.id.button_home);
        buttonPaste = findViewById(R.id.button_paste);

        String initialPath = DEFAULT_ROOT_PATH;
        if (savedInstanceState != null) {
            String savedPath = savedInstanceState.getString("CURRENT_PATH");
            if (savedPath != null) {
                initialPath = savedPath;
            }
            String clipPath = savedInstanceState.getString("CLIPBOARD_PATH");
            if (clipPath != null) {
                clipboardFile = new File(clipPath);
            }
            clipboardAction = savedInstanceState.getString("CLIPBOARD_ACTION");
        }

        currentDirectory = new File(initialPath);

        buttonUp.setOnClickListener(v -> navigateUp());
        buttonHome.setOnClickListener(v -> navigateHome());
        buttonPaste.setOnClickListener(v -> pasteClipboardFile());

        listFiles.setOnItemClickListener((parent, view, position, id) -> {
            FileAdapter adapter = (FileAdapter) parent.getAdapter();
            if (adapter != null) {
                File selected = adapter.getItem(position);
                if (selected != null) {
                    if (selected.isDirectory()) {
                        loadDirectory(selected);
                    } else {
                        openFile(selected);
                    }
                }
            }
        });

        listFiles.setOnItemLongClickListener((parent, view, position, id) -> {
            FileAdapter adapter = (FileAdapter) parent.getAdapter();
            if (adapter != null) {
                File selected = adapter.getItem(position);
                if (selected != null) {
                    showContextMenu(selected);
                }
            }
            return true;
        });

        updatePasteButtonState();
    }

    @Override
    protected void onResume() {
        super.onResume();
        checkPermissionsAndLoad();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        if (currentDirectory != null) {
            outState.putString("CURRENT_PATH", currentDirectory.getAbsolutePath());
        }
        if (clipboardFile != null) {
            outState.putString("CLIPBOARD_PATH", clipboardFile.getAbsolutePath());
        }
        if (clipboardAction != null) {
            outState.putString("CLIPBOARD_ACTION", clipboardAction);
        }
    }

    private void checkPermissionsAndLoad() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            if (!Environment.isExternalStorageManager()) {
                if (!permissionRequested) {
                    permissionRequested = true;
                    try {
                        Intent intent = new Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION);
                        intent.setData(Uri.fromParts("package", getPackageName(), null));
                        startActivity(intent);
                    } catch (Exception e) {
                        Intent intent = new Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION);
                        startActivity(intent);
                    }
                }
                return;
            }
        } else {
            if (checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
                if (!permissionRequested) {
                    permissionRequested = true;
                    requestPermissions(new String[]{
                            Manifest.permission.READ_EXTERNAL_STORAGE,
                            Manifest.permission.WRITE_EXTERNAL_STORAGE
                    }, 100);
                }
                return;
            }
        }
        loadDirectory(currentDirectory);
    }

    private void loadDirectory(File directory) {
        if (directory == null || !directory.exists()) {
            directory = new File(DEFAULT_ROOT_PATH);
        }
        currentDirectory = directory;
        textCurrentPath.setText(currentDirectory.getAbsolutePath());

        File[] filesArray = currentDirectory.listFiles();
        List<File> fileList = new ArrayList<>();

        if (filesArray != null) {
            List<File> dirs = new ArrayList<>();
            List<File> files = new ArrayList<>();
            for (File f : filesArray) {
                if (f.isDirectory()) {
                    dirs.add(f);
                } else {
                    files.add(f);
                }
            }
            Collections.sort(dirs, (f1, f2) -> f1.getName().compareToIgnoreCase(f2.getName()));
            Collections.sort(files, (f1, f2) -> f1.getName().compareToIgnoreCase(f2.getName()));
            fileList.addAll(dirs);
            fileList.addAll(files);
        }

        if (fileList.isEmpty()) {
            listFiles.setVisibility(ListView.GONE);
            textEmpty.setVisibility(TextView.VISIBLE);
        } else {
            textEmpty.setVisibility(TextView.GONE);
            listFiles.setVisibility(ListView.VISIBLE);
            FileAdapter adapter = new FileAdapter(this, fileList);
            listFiles.setAdapter(adapter);
        }

        File parent = currentDirectory.getParentFile();
        buttonUp.setEnabled(parent != null && currentDirectory.canRead());
    }

    private void navigateUp() {
        File parent = currentDirectory.getParentFile();
        if (parent != null) {
            loadDirectory(parent);
        }
    }

    private void navigateHome() {
        loadDirectory(new File(DEFAULT_ROOT_PATH));
    }

    private void openFile(File file) {
        Intent intent = new Intent(Intent.ACTION_VIEW);
        String extension = getFileExtension(file.getName());
        String mimeType = MimeTypeMap.getSingleton().getMimeTypeFromExtension(extension);
        if (mimeType == null) {
            mimeType = "*/*";
        }
        Uri uri = FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", file);
        intent.setDataAndType(uri, mimeType);
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try {
            startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(this, "No app to open file", Toast.LENGTH_SHORT).show();
        }
    }

    private String getFileExtension(String name) {
        int lastIndex = name.lastIndexOf('.');
        if (lastIndex >= 0 && lastIndex < name.length() - 1) {
            return name.substring(lastIndex + 1).toLowerCase();
        }
        return "";
    }

    private void showContextMenu(File file) {
        String[] options = {"Copia", "Sposta", "Elimina", "Rinomina"};
        new AlertDialog.Builder(this)
                .setTitle(file.getName())
                .setItems(options, (dialog, which) -> {
                    switch (which) {
                        case 0:
                            clipboardFile = file;
                            clipboardAction = ACTION_COPY;
                            updatePasteButtonState();
                            Toast.makeText(this, "Copied " + file.getName(), Toast.LENGTH_SHORT).show();
                            break;
                        case 1:
                            clipboardFile = file;
                            clipboardAction = ACTION_MOVE;
                            updatePasteButtonState();
                            Toast.makeText(this, "Moving " + file.getName(), Toast.LENGTH_SHORT).show();
                            break;
                        case 2:
                            confirmDelete(file);
                            break;
                        case 3:
                            showRenameDialog(file);
                            break;
                    }
                })
                .show();
    }

    private void updatePasteButtonState() {
        buttonPaste.setEnabled(clipboardFile != null && clipboardAction != null);
    }

    private void confirmDelete(File file) {
        new AlertDialog.Builder(this)
                .setTitle("Delete")
                .setMessage("Delete " + file.getName() + "?")
                .setPositiveButton("Delete", (dialog, which) -> {
                    boolean success = deleteRecursive(file);
                    if (success) {
                        Toast.makeText(this, "Deleted", Toast.LENGTH_SHORT).show();
                        loadDirectory(currentDirectory);
                    } else {
                        Toast.makeText(this, "Failed to delete", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private boolean deleteRecursive(File fileOrDir) {
        if (fileOrDir.isDirectory()) {
            File[] children = fileOrDir.listFiles();
            if (children != null) {
                for (File child : children) {
                    deleteRecursive(child);
                }
            }
        }
        return fileOrDir.delete();
    }

    private void showRenameDialog(File file) {
        EditText input = new EditText(this);
        input.setText(file.getName());

        new AlertDialog.Builder(this)
                .setTitle("Rename")
                .setView(input)
                .setPositiveButton("Rename", (dialog, which) -> {
                    String newName = input.getText().toString().trim();
                    if (!newName.isEmpty()) {
                        File target = new File(file.getParentFile(), newName);
                        if (file.renameTo(target)) {
                            Toast.makeText(this, "Renamed", Toast.LENGTH_SHORT).show();
                            loadDirectory(currentDirectory);
                        } else {
                            Toast.makeText(this, "Failed to rename", Toast.LENGTH_SHORT).show();
                        }
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void pasteClipboardFile() {
        if (clipboardFile == null || clipboardAction == null || !clipboardFile.exists()) {
            Toast.makeText(this, "Clipboard empty", Toast.LENGTH_SHORT).show();
            clipboardFile = null;
            clipboardAction = null;
            updatePasteButtonState();
            return;
        }

        File target = new File(currentDirectory, clipboardFile.getName());
        try {
            if (ACTION_COPY.equals(clipboardAction)) {
                if (clipboardFile.isDirectory()) {
                    copyDirectory(clipboardFile, target);
                } else {
                    copyFile(clipboardFile, target);
                }
                Toast.makeText(this, "Copied", Toast.LENGTH_SHORT).show();
            } else if (ACTION_MOVE.equals(clipboardAction)) {
                if (!clipboardFile.renameTo(target)) {
                    if (clipboardFile.isDirectory()) {
                        copyDirectory(clipboardFile, target);
                    } else {
                        copyFile(clipboardFile, target);
                    }
                    deleteRecursive(clipboardFile);
                }
                Toast.makeText(this, "Moved", Toast.LENGTH_SHORT).show();
                clipboardFile = null;
                clipboardAction = null;
                updatePasteButtonState();
            }
            loadDirectory(currentDirectory);
        } catch (IOException e) {
            Toast.makeText(this, "Operation failed", Toast.LENGTH_SHORT).show();
        }
    }

    private void copyFile(File src, File dst) throws IOException {
        try (InputStream in = new FileInputStream(src);
             OutputStream out = new FileOutputStream(dst)) {
            byte[] buf = new byte[8192];
            int len;
            while ((len = in.read(buf)) > 0) {
                out.write(buf, 0, len);
            }
        }
    }

    private void copyDirectory(File srcDir, File dstDir) throws IOException {
        if (!dstDir.exists()) {
            dstDir.mkdirs();
        }
        File[] files = srcDir.listFiles();
        if (files != null) {
            for (File file : files) {
                File target = new File(dstDir, file.getName());
                if (file.isDirectory()) {
                    copyDirectory(file, target);
                } else {
                    copyFile(file, target);
                }
            }
        }
    }
}
