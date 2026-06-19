package com.milkledger;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.TextView;
import java.util.List;

public class EditEntryAdapter extends BaseAdapter {
    private Context context;
    private List<DatabaseHelper.Entry> entries;
    private EditListener listener;

    public interface EditListener {
        void onEdit(int entryId, double currentLiters);
        void onDelete(int entryId);
    }

    public EditEntryAdapter(Context c, List<DatabaseHelper.Entry> list, EditListener l) {
        this.context = c;
        this.entries = list;
        this.listener = l;
    }

    @Override
    public int getCount() { return entries.size(); }
    @Override
    public Object getItem(int p) { return entries.get(p); }
    @Override
    public long getItemId(int p) { return entries.get(p).id; }

    @Override
    public View getView(int pos, View convertView, ViewGroup parent) {
        if (convertView == null) {
            convertView = LayoutInflater.from(context).inflate(R.layout.item_report_entry, parent, false);
        }

        DatabaseHelper.Entry e = entries.get(pos);
        TextView tvSeller = convertView.findViewById(R.id.tvSeller);
        TextView tvDetails = convertView.findViewById(R.id.tvDetails);
        Button btnEdit = convertView.findViewById(R.id.btnEdit);
        Button btnDelete = convertView.findViewById(R.id.btnDelete);

        tvSeller.setText(e.sellerNumber + " - " + e.sellerName);
        tvDetails.setText("Date: " + e.date + " | Liters: " + e.liters + " | Amount: " + String.format("%.2f", e.amount));

        btnEdit.setOnClickListener(v -> listener.onEdit(e.id, e.liters));
        btnDelete.setOnClickListener(v -> listener.onDelete(e.id));

        return convertView;
    }
}
