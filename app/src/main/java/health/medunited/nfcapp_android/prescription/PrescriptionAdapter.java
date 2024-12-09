package health.medunited.nfcapp_android.prescription;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.List;

import health.medunited.nfcapp_android.R;

public class PrescriptionAdapter extends RecyclerView.Adapter<PrescriptionAdapter.PrescriptionViewHolder> {

    private final List<Prescription> prescriptions;
    private final OnItemClickListener listener;

    public PrescriptionAdapter(List<Prescription> prescriptions, OnItemClickListener listener) {
        this.prescriptions = prescriptions;
        this.listener = listener;
    }

    @NonNull
    @Override
    public PrescriptionViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_prescription_card, parent, false);
        return new PrescriptionViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull PrescriptionViewHolder holder, int position) {
        Prescription prescription = prescriptions.get(position);
        holder.bind(prescription, listener);
    }

    @Override
    public int getItemCount() {
        return prescriptions.size();
    }

    public interface OnItemClickListener {
        void setSelect(Prescription prescription, boolean select);

        boolean isSelected(Prescription prescription);
    }

    static class PrescriptionViewHolder extends RecyclerView.ViewHolder {
        CheckBox checkmark;
        TextView medicationName;
        TextView medicationCode;
        TextView quantity;
        View divider;
        TextView hint;

        PrescriptionViewHolder(@NonNull View itemView) {
            super(itemView);
            medicationName = itemView.findViewById(R.id.medicationName);
            medicationCode = itemView.findViewById(R.id.medicationDetail);
            quantity = itemView.findViewById(R.id.quantity);
            checkmark = itemView.findViewById(R.id.checkBox);
            divider = itemView.findViewById(R.id.divider);
            hint = itemView.findViewById(R.id.hint);
        }

        void bind(Prescription prescription, OnItemClickListener listener) {
            // String medicationCode = prescription.getMedicationCode();
            medicationName.setText(
                    switch (prescription.getPrescriptionType()) {
                        case PZN, FREETEXT, INGREDIENT -> prescription.getMedicationName();
                        case COMPOUNDING -> "Rezeptur";
                        case UNKNOWN -> "";
                    });
            medicationCode.setText(
                    switch (prescription.getPrescriptionType()) {
                        case PZN -> "PZN: " + prescription.getMedicationCode();
                        case FREETEXT, INGREDIENT, COMPOUNDING, UNKNOWN -> "";
                    });
            quantity.setText("x" + prescription.getQuantity());

            DateTimeFormatter formatter = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM);
            LocalDate expiryDate = prescription.getExpiryDate();
            if (expiryDate != null && !LocalDate.now().isAfter(expiryDate)) {
                listener.setSelect(prescription, false);
                checkmark.setVisibility(View.INVISIBLE);
                hint.setText("Verordnung seit " + expiryDate.format(formatter) + " nicht mehr einlösbar.");
                hint.setVisibility(View.VISIBLE);
            } else {
                listener.setSelect(prescription, true);
                LocalDate acceptDate = prescription.getAcceptDate();
                if (acceptDate != null && LocalDate.now().isAfter(acceptDate)) {
                    hint.setText("Verordnung voraussichtlich seit " + expiryDate.format(formatter) + " nicht mehr von der Krankenkasse akzeptiert.");
                    hint.setVisibility(View.VISIBLE);
                } else {
                    hint.setVisibility(View.INVISIBLE);
                }
                View.OnClickListener onClickListener = v -> {
                    updateSelection(!checkmark.isChecked());
                };
                itemView.setOnClickListener(onClickListener);
                checkmark.setOnCheckedChangeListener((buttonView, isChecked) -> {
                    updateSelection(isChecked);
                    listener.setSelect(prescription, isChecked);
                });
            }
            updateSelection(listener.isSelected(prescription));
        }

        void updateSelection(boolean isSelected) {
            if (checkmark.isChecked() != isSelected) {
                checkmark.setChecked(isSelected);
            }
        }
    }

}
