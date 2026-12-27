package com.aqarcom.app.ui.admin;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.view.LayoutInflater;
import android.view.View;

import androidx.annotation.DrawableRes;
import androidx.core.content.ContextCompat;

import com.aqarcom.app.R;
import com.aqarcom.app.data.model.AdminUserRequest;
import com.aqarcom.app.data.model.ApiError;
import com.aqarcom.app.data.model.NewPasswordRequest;
import com.aqarcom.app.data.model.PageMeta;
import com.aqarcom.app.data.model.ReasonRequest;
import com.aqarcom.app.data.model.RoleRequest;
import com.aqarcom.app.data.model.User;
import com.aqarcom.app.data.network.ApiCallback;
import com.aqarcom.app.data.network.ApiClient;
import com.aqarcom.app.databinding.ActivityAdminUserBinding;
import com.aqarcom.app.databinding.ItemMenuRowBinding;
import com.aqarcom.app.ui.base.BaseActivity;
import com.aqarcom.app.ui.common.Labels;
import com.aqarcom.app.ui.common.Ui;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.gson.JsonObject;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

public class AdminUserActivity extends BaseActivity {
    private static final String EXTRA_ID = "id";

    private ActivityAdminUserBinding b;
    private String editId;
    private User user;
    private final Map<String, String> roles = new LinkedHashMap<>();

    public static Intent editIntent(Context c, String id) {
        return new Intent(c, AdminUserActivity.class).putExtra(EXTRA_ID, id);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        b = ActivityAdminUserBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());
        editId = getIntent().getStringExtra(EXTRA_ID);
        setupToolbar(b.toolbar, getString(editId == null ? R.string.admin_new_user : R.string.admin_edit_user), true);

        for (Map.Entry<String, String> e : Labels.ROLES.entrySet()) if (!"admin".equals(e.getKey())) roles.put(e.getKey(), e.getValue());
        Ui.dropdown(b.ddRole, roles);
        Ui.dropdown(b.ddCity, Labels.CITIES);
        Ui.dropdown(b.ddVerification, verificationLabels());
        Ui.dropdown(b.ddStatus, Labels.ACCOUNT);
        b.ddRole.setOnItemClickListener((p, v, pos, id) -> toggleContractorFields());
        b.btnSave.setOnClickListener(v -> save());

        if (editId == null) {
            Ui.dropdownSelect(b.ddRole, roles, "user");
            Ui.dropdownSelect(b.ddStatus, Labels.ACCOUNT, "active");
            Ui.dropdownSelect(b.ddVerification, verificationLabels(), "none");
            toggleContractorFields();
        } else {
            b.tilPassword.setVisibility(View.GONE);
            b.tilStatus.setVisibility(View.GONE);
            b.tilRole.setEnabled(false);
            load();
        }
    }

    private Map<String, String> verificationLabels() {
        Map<String, String> m = new LinkedHashMap<>();
        for (String k : new String[]{"none", "pending", "verified", "rejected"}) m.put(k, Labels.of(Labels.VERIFICATION, k));
        return m;
    }

    private String selectedRole() {
        return user != null ? user.role : Ui.dropdownKey(b.ddRole, roles);
    }

    private void toggleContractorFields() {
        boolean contractor = "contractor".equals(selectedRole());
        b.tilCompany.setVisibility(contractor ? View.VISIBLE : View.GONE);
        b.tilVerification.setVisibility(contractor ? View.VISIBLE : View.GONE);
    }

    private void load() {
        b.btnSave.setEnabled(false);
        ApiClient.admin().user(editId).enqueue(new ApiCallback<JsonObject>() {
            @Override public void onSuccess(JsonObject data, PageMeta meta) {
                user = ApiClient.GSON.fromJson(data.get("user"), User.class);
                b.btnSave.setEnabled(true);
                fill(user);
                JsonObject c = Js.obj(data, "counts");
                if (c != null) {
                    b.tvCounts.setVisibility(View.VISIBLE);
                    b.tvCounts.setText("إعلانات: " + Js.count(c, "properties") + "  ·  مناقصات: " + Js.count(c, "tenders") + "  ·  عروض: " + Js.count(c, "bids"));
                }
                buildActions();
            }

            @Override public void onError(ApiError e) { Ui.error(b.getRoot(), e); }
        });
    }

    private void fill(User u) {
        b.groupPills.setVisibility(View.VISIBLE);
        Ui.accountPill(b.tvAccount, u.status);
        if ("contractor".equals(u.role)) Ui.verificationPill(b.tvVerification, u.verificationStatus);
        else b.tvVerification.setVisibility(View.GONE);
        if ("admin".equals(u.role)) b.ddRole.setText(Labels.of(Labels.ROLES, "admin"), false);
        else Ui.dropdownSelect(b.ddRole, roles, u.role);
        b.etName.setText(u.fullName);
        b.etEmail.setText(u.email);
        b.etPhone.setText(u.phone);
        b.etWhatsapp.setText(u.whatsapp);
        b.etCompany.setText(u.companyName);
        Ui.dropdownSelect(b.ddCity, Labels.CITIES, u.city);
        Ui.dropdownSelect(b.ddVerification, verificationLabels(), u.verificationStatus);
        toggleContractorFields();
    }

    private AdminUserRequest collect() {
        Ui.clearErrors(b.tilName, b.tilEmail, b.tilPhone, b.tilPassword, b.tilCompany, b.tilRole);
        boolean ok = Ui.require(b.tilName, b.etName, getString(R.string.error_required));
        ok &= Ui.require(b.tilEmail, b.etEmail, getString(R.string.error_required));
        ok &= Ui.require(b.tilPhone, b.etPhone, getString(R.string.error_required));
        AdminUserRequest r = new AdminUserRequest();
        r.fullName = Ui.text(b.etName);
        r.email = Ui.text(b.etEmail);
        r.phone = Ui.text(b.etPhone);
        r.whatsapp = Ui.text(b.etWhatsapp);
        r.city = Ui.dropdownKey(b.ddCity, Labels.CITIES);
        String role = selectedRole();
        if ("contractor".equals(role)) {
            r.companyName = Ui.text(b.etCompany);
            r.verificationStatus = Ui.dropdownKey(b.ddVerification, verificationLabels());
            if (r.companyName.isEmpty()) { b.tilCompany.setError(getString(R.string.error_required)); ok = false; }
        }
        if (editId == null) {
            r.role = role;
            r.status = Ui.dropdownKey(b.ddStatus, Labels.ACCOUNT);
            r.password = Ui.text(b.etPassword);
            if (role == null) { b.tilRole.setError(getString(R.string.error_required)); ok = false; }
            if (r.password.length() < 8) { b.tilPassword.setError("8 محارف على الأقل، حروف وأرقام"); ok = false; }
        }
        return ok ? r : null;
    }

    private void save() {
        Ui.hideKeyboard(this);
        AdminUserRequest r = collect();
        if (r == null) return;
        Ui.busy(b.btnSave, true);
        ApiCallback<User> cb = new ApiCallback<User>() {
            @Override public void onSuccess(User u, PageMeta meta) {
                Ui.toast(AdminUserActivity.this, editId == null ? "تم إنشاء الحساب" : "تم حفظ التعديلات");
                finish();
            }

            @Override public void onError(ApiError e) {
                Ui.busy(b.btnSave, false);
                Map<String, TextInputLayout> fields = new HashMap<>();
                fields.put("fullName", b.tilName);
                fields.put("email", b.tilEmail);
                fields.put("phone", b.tilPhone);
                fields.put("whatsapp", b.tilWhatsapp);
                fields.put("password", b.tilPassword);
                fields.put("companyName", b.tilCompany);
                Ui.showFieldErrors(e, fields);
                Ui.error(b.getRoot(), e);
            }
        };
        if (editId == null) ApiClient.admin().createUser(r).enqueue(cb);
        else ApiClient.admin().updateUser(editId, r).enqueue(cb);
    }

    private void buildActions() {
        b.actionsContainer.removeAllViews();
        if (user == null || "admin".equals(user.role)) {
            b.labelActions.setVisibility(View.GONE);
            b.cardActions.setVisibility(View.GONE);
            return;
        }
        b.labelActions.setVisibility(View.VISIBLE);
        b.cardActions.setVisibility(View.VISIBLE);
        String s = user.status == null ? "" : user.status;
        if ("pending".equals(s) || "rejected".equals(s)) action(R.drawable.ic_check, "الموافقة على الحساب", false, () -> statusAction("approve", false));
        if ("pending".equals(s)) action(R.drawable.ic_close, "رفض الحساب", true, () -> statusAction("reject", true));
        if ("active".equals(s) || "pending".equals(s)) action(R.drawable.ic_lock, "إيقاف الحساب", true, () -> statusAction("suspend", true));
        if ("suspended".equals(s)) action(R.drawable.ic_check, "إعادة تفعيل الحساب", false, () -> statusAction("reactivate", false));
        action(R.drawable.ic_person, "تغيير صفة الحساب", false, this::changeRole);
        action(R.drawable.ic_lock, getString(R.string.admin_set_password), false, this::setPassword);
        if ("property_owner".equals(user.role) || "project_owner".equals(user.role)) {
            action(R.drawable.ic_home, "إعلانات هذا المستخدم", false,
                    () -> startActivity(AdminPropertiesActivity.ownerIntent(this, user.id, user.fullName)));
            action(R.drawable.ic_gavel, "مناقصات هذا المستخدم", false,
                    () -> startActivity(AdminTendersActivity.ownerIntent(this, user.id, user.fullName)));
        }
        if ("contractor".equals(user.role)) action(R.drawable.ic_list, "عروض هذا المتعهد", false,
                () -> startActivity(AdminBidsActivity.contractorIntent(this, user.id, user.fullName)));
        action(R.drawable.ic_delete, getString(R.string.admin_delete_user), true, this::deleteUser);
    }

    private void action(@DrawableRes int icon, String label, boolean danger, Runnable run) {
        ItemMenuRowBinding r = ItemMenuRowBinding.inflate(getLayoutInflater(), b.actionsContainer, true);
        r.ivIcon.setImageResource(icon);
        r.tvLabel.setText(label);
        if (danger) {
            int red = ContextCompat.getColor(this, R.color.aq_red);
            r.tvLabel.setTextColor(red);
            r.ivIcon.setColorFilter(red);
        }
        r.getRoot().setOnClickListener(v -> run.run());
    }

    private ApiCallback<User> refreshAfter(String message) {
        return new ApiCallback<User>() {
            @Override public void onSuccess(User u, PageMeta meta) {
                Ui.snack(b.getRoot(), message);
                load();
            }

            @Override public void onError(ApiError e) { Ui.error(b.getRoot(), e); }
        };
    }

    private void statusAction(String action, boolean needsReason) {
        String title = action.equals("approve") ? "الموافقة على الحساب" : action.equals("reject") ? "رفض الحساب"
                : action.equals("suspend") ? "إيقاف الحساب" : "إعادة تفعيل الحساب";
        if (needsReason) {
            Ui.prompt(this, title, "السبب (يصل لصاحب الحساب)", true,
                    reason -> ApiClient.admin().userAction(editId, action, new ReasonRequest(reason)).enqueue(refreshAfter("تم تنفيذ الإجراء")));
        } else {
            Ui.confirm(this, title, user.fullName, getString(R.string.confirm),
                    () -> ApiClient.admin().userAction(editId, action, new ReasonRequest("")).enqueue(refreshAfter("تم تنفيذ الإجراء")));
        }
    }

    private void changeRole() {
        String[] keys = roles.keySet().toArray(new String[0]);
        String[] names = roles.values().toArray(new String[0]);
        new MaterialAlertDialogBuilder(this)
                .setTitle("الصفة الجديدة")
                .setItems(names, (d, which) -> Ui.prompt(this, "تغيير الصفة إلى: " + names[which], "سبب التغيير", true,
                        reason -> ApiClient.admin().changeRole(editId, new RoleRequest(keys[which], reason)).enqueue(refreshAfter("تم تغيير الصفة"))))
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void setPassword() {
        View v = LayoutInflater.from(this).inflate(R.layout.dialog_input, null, false);
        TextInputLayout til = v.findViewById(R.id.input_layout);
        TextInputEditText et = v.findViewById(R.id.input_text);
        til.setHint("كلمة المرور الجديدة");
        et.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        androidx.appcompat.app.AlertDialog d = new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.admin_set_password)
                .setMessage("سيُسجَّل خروج المستخدم من كل الأجهزة ويصله إشعار.")
                .setView(v)
                .setPositiveButton(R.string.save, null)
                .setNegativeButton(R.string.cancel, null)
                .create();
        d.setOnShowListener(x -> d.getButton(androidx.appcompat.app.AlertDialog.BUTTON_POSITIVE).setOnClickListener(btn -> {
            String p = Ui.text(et);
            if (p.length() < 8 || !p.matches(".*[A-Za-z].*") || !p.matches(".*\\d.*")) {
                til.setError("8 محارف على الأقل، حروف وأرقام");
                return;
            }
            d.dismiss();
            ApiClient.admin().setPassword(editId, new NewPasswordRequest(p)).enqueue(new ApiCallback<JsonObject>() {
                @Override public void onSuccess(JsonObject data, PageMeta meta) { Ui.snack(b.getRoot(), "تم تعيين كلمة المرور الجديدة"); }
                @Override public void onError(ApiError e) { Ui.error(b.getRoot(), e); }
            });
        }));
        d.show();
    }

    private void deleteUser() {
        Ui.confirm(this, getString(R.string.admin_delete_user),
                "سيُحذف حساب «" + user.fullName + "» نهائياً، وتُحذف إعلاناته ومناقصاته، وتُسحب عروضه على المناقصات المفتوحة. سجلات الدفع تبقى محفوظة.",
                getString(R.string.admin_delete_user),
                () -> ApiClient.admin().deleteUser(editId).enqueue(new ApiCallback<JsonObject>() {
                    @Override public void onSuccess(JsonObject data, PageMeta meta) {
                        Ui.toast(AdminUserActivity.this, "تم حذف الحساب");
                        finish();
                    }

                    @Override public void onError(ApiError e) { Ui.error(b.getRoot(), e); }
                }));
    }
}
