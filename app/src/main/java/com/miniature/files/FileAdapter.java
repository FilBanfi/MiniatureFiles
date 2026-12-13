package com.miniature.files;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.TextView;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class FileAdapter extends BaseAdapter {

    private final List<File> files;
    private final LayoutInflater inflater;
    private final SimpleDateFormat dateFormat;

    public FileAdapter(Context context, List<File> files) {
        this.files = files;
        this.inflater = LayoutInflater.from(context);
        this.dateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault());
    }

    @Override
    public int getCount() {
        return files.size();
    }

    @Override
    public File getItem(int position) {
        return files.get(position);
    }

    @Override
    public long getItemId(int position) {
        return position;
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        ViewHolder holder;
        if (convertView == null) {
            convertView = inflater.inflate(R.layout.item_file, parent, false);
            holder = new ViewHolder();
            holder.textFileName = convertView.findViewById(R.id.text_file_name);
            holder.textFileInfo = convertView.findViewById(R.id.text_file_info);
            convertView.setTag(holder);
        } else {
            holder = (ViewHolder) convertView.getTag();
        }

        File file = getItem(position);
        if (file != null) {
            String name = file.getName();
            if (file.isDirectory()) {
                holder.textFileName.setText(name + "/");
                String dateStr = dateFormat.format(new Date(file.lastModified()));
                holder.textFileInfo.setText(dateStr);
            } else {
                holder.textFileName.setText(name);
                String sizeStr = formatSize(file.length());
                String dateStr = dateFormat.format(new Date(file.lastModified()));
                holder.textFileInfo.setText(sizeStr + " | " + dateStr);
            }
        }

        return convertView;
    }

    private String formatSize(long size) {
        if (size < 1024) {
            return size + " B";
        }
        int exp = (int) (Math.log(size) / Math.log(1024));
        char unit = "KMGTPE".charAt(exp - 1);
        return String.format(Locale.getDefault(), "%.1f %cB", size / Math.pow(1024, exp), unit);
    }

    private static class ViewHolder {
        TextView textFileName;
        TextView textFileInfo;
    }
}
