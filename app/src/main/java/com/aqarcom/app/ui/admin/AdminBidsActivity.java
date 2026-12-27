package com.aqarcom.app.ui.admin;

import android.content.Context;
import android.content.Intent;
import android.view.LayoutInflater;

import com.aqarcom.app.R;
import com.aqarcom.app.data.model.ApiResponse;
import com.aqarcom.app.data.model.BidRequest;
import com.aqarcom.app.data.network.ApiClient;
import com.aqarcom.app.databinding.DialogAdminBidBinding;
import com.aqarcom.app.databinding.ItemAdminRowBinding;
import com.aqarcom.app.ui.common.Fmt;
import com.aqarcom.app.ui.common.Labels;
import com.aqarcom.app.ui.common.Ui;
import com.aqarcom.app.ui.tender.TenderDetailActivity;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.gson.JsonObject;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import retrofit2.Call;

public class AdminBidsActivity extends AdminListActivity<JsonObject> {
    private static final String EXTRA_TENDER = "tender";
    private static final String EXTRA_CONTRACTOR = "contractor";
    private static final String EXTRA_NAME = "name";

    public static Intent tenderIntent(Context c, String tenderId, String title) {
        return new Intent(c, AdminBidsActivity.class).putExtra(EXTRA_TENDER, tenderId).putExtra(EXTRA_NAME, title);
    }

    public static Intent contractorIntent(Context c, String contractorId, String name) {
        return new Intent(c, AdminBidsActivity.class).putExtra(EXTRA_CONTRACTOR, contractorId).putExtra(EXTRA_NAME, name);
    }

    @Override protected String screenTitle() {
        String name = getIntent().getStringExtra(EXTRA_NAME);
        return name == null ? getString(R.string.admin_bids) : getString(R.string.admin_bids) + " · " + name;
    }

    @Override protected boolean searchable() { return false; }

    @Override protected String filterParam() { return "includeWithdrawn"; }

    @Override protected Map<String, String> filters() {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("", "الفعّالة");
        m.put("true", "مع المسحوبة");
        return m;
    }

    @Override protected void addParams(Map<String, String> params) {
        String t = getIntent().getStringExtra(EXTRA_TENDER);
        String c = getIntent().getStringExtra(EXTRA_CONTRACTOR);
        if (t != null) params.put("tender", t);
        if (c != null) params.put("contractor", c);
    }

    @Override protected Call<ApiResponse<List<JsonObject>>> request(Map<String, String> params) {
        return ApiClient.admin().bids(params);
    }

    private boolean editable(JsonObject bid) {
        JsonObject t = Js.obj(bid, "tender");
        if (t == null || !"open".equals(Js.str(t, "status")) || Js.bool(bid, "isWithdrawn")) return false;
        java.util.Date d = Fmt.parse(Js.str(t, "deadline"));
        return d != null && d.getTime() > System.currentTimeMillis();
    }

    @Override protected void bind(ItemAdminRowBinding v, JsonObject bid) {
        if (Js.bool(bid, "isWithdrawn")) Ui.pill(v.tvStatus, "مسحوب", Ui.Tone.NEUTRAL);
        else {
            String o = Js.str(bid, "outcome");
            Ui.pill(v.tvStatus, Labels.of(Labels.OUTCOME, o), "won".equals(o) ? Ui.Tone.ACTIVE : "lost".equals(o) ? Ui.Tone.DANGER : Ui.Tone.PENDING);
        }
        JsonObject t = Js.obj(bid, "tender");
        if (t != null) Ui.tenderPill(v.tvBadge, Js.str(t, "status"));
        v.tvTitle.setText(Js.firstNonEmpty(Js.str(bid, "contractor", "companyName"), Js.str(bid, "contractor", "fullName")));
        v.tvSubtitle.setText(getString(R.string.total_price) + ": " + Fmt.number(Js.num(bid, "totalPrice")) + "  ·  " + (int) Js.num(bid, "durationDays") + " " + getString(R.string.days_unit));
        v.tvMeta.setText(Js.firstNonEmpty(Js.str(t, "title")) + "  ·  " + Fmt.dateTime(Js.str(bid, "submittedAt")));
        v.btnMore.setVisibility(editable(bid) ? android.view.View.VISIBLE : android.view.View.GONE);
    }

    @Override protected void onItemClick(JsonObject bid) {
        JsonObject t = Js.obj(bid, "tender");
        if (!editable(bid)) {
            if (t != null) startActivity(TenderDetailActivity.intent(this, Js.id(t)));
            Ui.snack(b.getRoot(), "العروض مقفلة بعد إغلاق المناقصة (FR-13)");
            return;
        }
        onItemMore(bid);
    }

    @Override protected void onItemMore(JsonObject bid) {
        new MaterialAlertDialogBuilder(this)
                .setTitle(Js.firstNonEmpty(Js.str(bid, "contractor", "companyName"), Js.str(bid, "contractor", "fullName")))
                .setItems(new String[]{"تعديل العرض", "حذف العرض"}, (d, w) -> {
                    if (w == 0) edit(bid);
                    else Ui.confirm(this, "حذف العرض", "سيُحذف العرض ويصل المتعهد إشعار، ويمكنه التقديم من جديد قبل الإغلاق.", "حذف",
                            () -> ApiClient.admin().deleteBid(Js.id(bid)).enqueue(after("تم حذف العرض")));
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void edit(JsonObject bid) {
        DialogAdminBidBinding v = DialogAdminBidBinding.inflate(LayoutInflater.from(this));
        v.etPrice.setText(String.valueOf((long) Js.num(bid, "totalPrice")));
        v.etDays.setText(String.valueOf((int) Js.num(bid, "durationDays")));
        v.etNotes.setText(Js.str(bid, "notes"));
        androidx.appcompat.app.AlertDialog d = new MaterialAlertDialogBuilder(this)
                .setTitle("تعديل العرض")
                .setView(v.getRoot())
                .setPositiveButton(R.string.save, null)
                .setNegativeButton(R.string.cancel, null)
                .create();
        d.setOnShowListener(x -> d.getButton(androidx.appcompat.app.AlertDialog.BUTTON_POSITIVE).setOnClickListener(btn -> {
            Double price = Ui.parseDouble(Ui.text(v.etPrice));
            Integer days = Ui.parseInt(Ui.text(v.etDays));
            Ui.clearErrors(v.tilPrice, v.tilDays);
            if (price == null || price <= 0) { v.tilPrice.setError(getString(R.string.error_required)); return; }
            if (days == null || days < 1) { v.tilDays.setError(getString(R.string.error_required)); return; }
            d.dismiss();
            ApiClient.admin().updateBid(Js.id(bid), new BidRequest(price, days, Ui.text(v.etNotes))).enqueue(after("تم تعديل العرض"));
        }));
        d.show();
    }

    @Override protected int emptyIcon() { return R.drawable.ic_gavel; }
}
