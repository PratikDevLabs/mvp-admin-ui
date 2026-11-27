package com.mvp.admin;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/** Devices list ka adapter (Android IDs) — har row mein remove button. */
public class DeviceAdapter extends BaseAdapter {

    public interface Listener {
        void onRemove(String device);
    }

    private final android.content.Context ctx;
    private final List<String> items = new ArrayList<>();
    private final Listener listener;

    public DeviceAdapter(android.content.Context ctx, Listener listener) {
        this.ctx = ctx;
        this.listener = listener;
    }

    public void setData(List<String> data) {
        items.clear();
        if (data != null) items.addAll(data);
        notifyDataSetChanged();
    }

    @Override public int getCount() { return items.size(); }
    @Override public Object getItem(int i) { return items.get(i); }
    @Override public long getItemId(int i) { return i; }

    @Override
    public View getView(int pos, View convertView, ViewGroup parent) {
        View v = convertView;
        if (v == null) {
            v = LayoutInflater.from(ctx).inflate(R.layout.row_device, parent, false);
        }
        final String dev = items.get(pos);
        TextView tvDev = v.findViewById(R.id.devId);
        Button btnRemove = v.findViewById(R.id.btnRemoveDev);

        tvDev.setText(dev);
        btnRemove.setOnClickListener(vv -> listener.onRemove(dev));
        return v;
    }
}
