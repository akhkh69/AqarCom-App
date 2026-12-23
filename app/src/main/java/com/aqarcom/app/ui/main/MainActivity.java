package com.aqarcom.app.ui.main;

import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.aqarcom.app.R;
import com.aqarcom.app.data.model.User;
import com.aqarcom.app.data.network.TokenManager;
import com.aqarcom.app.ui.account.ChangePasswordActivity;
import com.aqarcom.app.ui.account.EditProfileActivity;
import com.aqarcom.app.ui.account.VerificationActivity;
import com.aqarcom.app.ui.auth.AuthRouter;
import com.aqarcom.app.ui.base.BaseActivity;
import com.aqarcom.app.ui.common.Labels;
import com.aqarcom.app.ui.common.Ui;
import com.aqarcom.app.ui.property.MyPropertiesActivity;
import com.aqarcom.app.ui.property.PropertyFormActivity;
import com.aqarcom.app.ui.tender.MyBidsActivity;
import com.aqarcom.app.ui.tender.TenderFormActivity;
import com.google.android.material.button.MaterialButton;

public class MainActivity extends BaseActivity {
    private LinearLayout root;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER);
        int p = Ui.dp(this, 24);
        root.setPadding(p, p, p, p);
        root.setBackgroundResource(R.color.aq_sand);
        setContentView(root);
    }

    @Override
    protected void onResume() {
        super.onResume();
        root.removeAllViews();
        User u = TokenManager.get(this).getUser();

        TextView title = new TextView(this);
        title.setGravity(Gravity.CENTER);
        title.setTextAppearance(R.style.TextAppearance_Aq_Title);
        title.setText(u == null ? "أهلاً بك، أنت تتصفّح كزائر" : "أهلاً " + u.fullName + "\n" + Labels.of(Labels.ROLES, u.role));
        root.addView(title);

        if (u == null) {
            button(getString(R.string.login), () -> AuthRouter.openLogin(this));
            return;
        }
        button(getString(R.string.edit_profile), () -> startActivity(new Intent(this, EditProfileActivity.class)));
        button(getString(R.string.change_password), () -> startActivity(new Intent(this, ChangePasswordActivity.class)));
        if (TokenManager.Roles.PROPERTY_OWNER.equals(u.role)) {
            button(getString(R.string.my_properties), () -> startActivity(new Intent(this, MyPropertiesActivity.class)));
            button(getString(R.string.add_property), () -> startActivity(new Intent(this, PropertyFormActivity.class)));
        }
        if (TokenManager.Roles.PROJECT_OWNER.equals(u.role)) {
            button(getString(R.string.new_tender), () -> startActivity(new Intent(this, TenderFormActivity.class)));
        }
        if (TokenManager.Roles.CONTRACTOR.equals(u.role)) {
            button(getString(R.string.my_bids), () -> startActivity(new Intent(this, MyBidsActivity.class)));
            button(getString(R.string.verification), () -> startActivity(new Intent(this, VerificationActivity.class)));
        }
        button(getString(R.string.logout), () -> AuthRouter.logout(this));
    }

    private void button(String text, Runnable action) {
        MaterialButton btn = new MaterialButton(this);
        btn.setText(text);
        btn.setOnClickListener(v -> action.run());
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = Ui.dp(this, 12);
        root.addView(btn, lp);
    }
}