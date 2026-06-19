package com.milkledger;

import android.os.Bundle;
import android.print.PrintAttributes;
import android.print.PrintDocumentAdapter;
import android.print.PrintManager;
import android.webkit.WebView;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import java.util.List;

public class MonthlyReportActivity extends AppCompatActivity {
    private TextView tvTitle;
    private WebView webView;
    private Button btnPrint, btnShare;
    private DatabaseHelper db;
    private SessionManager sessionManager;
    private int sellerId = -1;
    private boolean isEndSession = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_monthly_report);

        tvTitle = findViewById(R.id.tvTitle);
        webView = findViewById(R.id.webView);
        btnPrint = findViewById(R.id.btnPrint);
        btnShare = findViewById(R.id.btnShare);
        db = new DatabaseHelper(this);
        sessionManager = new SessionManager(this);

        sellerId = getIntent().getIntExtra("seller_id", -1);
        isEndSession = getIntent().getBooleanExtra("end_session", false);

        if (sellerId > 0) {
            Seller seller = db.getSeller(sellerId);
            tvTitle.setText("Report: " + (seller != null ? seller.getName() : "Unknown"));
        } else {
            tvTitle.setText("Summary: " + sessionManager.getCurrentSession());
        }

        generateReport();
        btnPrint.setOnClickListener(v -> printReport());
        btnShare.setOnClickListener(v -> shareReport());
    }

    private void generateReport() {
        StringBuilder html = new StringBuilder();
        html.append("<html><head><style>")
            .append("body{font-family:Arial;padding:20px;background:#f5f5f5;} ")
            .append(".header{background:#2E7D32;color:white;padding:20px;text-align:center;border-radius:10px;margin-bottom:20px;} ")
            .append(".logo{font-size:32px;font-weight:bold;margin-bottom:5px;} ")
            .append(".tagline{font-size:14px;opacity:0.9;} ")
            .append("table{width:100%;border-collapse:collapse;margin:15px 0;background:white;border-radius:8px;overflow:hidden;} ")
            .append("th,td{border:1px solid #ddd;padding:12px;text-align:center;} ")
            .append("th{background:#2E7D32;color:white;} ")
            .append(".total-row{background:#e8f5e9;font-weight:bold;} ")
            .append(".balance-positive{color:#2E7D32;font-weight:bold;font-size:18px;} ")
            .append(".balance-negative{color:#D32F2F;font-weight:bold;font-size:18px;} ")
            .append(".summary{background:white;padding:20px;margin:15px 0;border-left:5px solid #2E7D32;border-radius:8px;} ")
            .append(".section-title{color:#2E7D32;font-size:18px;font-weight:bold;margin:20px 0 10px 0;} ")
            .append("</style></head><body>");

        html.append("<div class='header'>");
        html.append("<div class='logo'>Malana Milk Traders</div>");
        html.append("<div class='tagline'>Fresh Milk Daily - Quality Guaranteed</div>");
        html.append("<p>Session: ").append(sessionManager.getCurrentSession()).append("</p>");
        html.append("</div>");

        if (sellerId > 0) {
            generateSingleSellerReport(html);
        } else {
            generateAllSellersReport(html);
        }

        html.append("</body></html>");
        webView.loadDataWithBaseURL(null, html.toString(), "text/html", "UTF-8", null);
    }

    private void generateSingleSellerReport(StringBuilder html) {
        Seller seller = db.getSeller(sellerId);
        if (seller == null) return;

        html.append("<div class='summary'>");
        html.append("<h3>").append(seller.getName()).append(" (").append(seller.getSellerNumber()).append(")</h3>");
        html.append("<p>Phone: ").append(seller.getPhone()).append("</p>");
        html.append("<p>Rate: ").append(seller.getPricePerLiter()).append("/Liter</p>");
        html.append("</div>");

        html.append("<div class='section-title'>Milk Entries</div>");
        html.append("<table><tr><th>Date</th><th>Liters</th><th>Rate</th><th>Amount</th></tr>");

        List<DatabaseHelper.Entry> entries = db.getEntriesBySeller(sellerId,
            sessionManager.getCurrentSession());
        double totalLiters = 0;
        double totalAmount = 0;

        for (DatabaseHelper.Entry e : entries) {
            html.append("<tr><td>").append(e.date).append("</td><td>")
                .append(String.format("%.2f", e.liters)).append("</td><td>")
                .append(String.format("%.2f", e.amount / e.liters)).append("</td><td>")
                .append(String.format("%.2f", e.amount)).append("</td></tr>");
            totalLiters += e.liters;
            totalAmount += e.amount;
        }

        html.append("<tr class='total-row'><td>TOTAL</td><td>")
            .append(String.format("%.2f", totalLiters)).append("</td><td>-</td><td>")
            .append(String.format("%.2f", totalAmount)).append("</td></tr>");
        html.append("</table>");

        html.append("<div class='section-title'>Cash Payments (You Paid)</div>");
        html.append("<table><tr><th>Date</th><th>Amount</th><th>Notes</th></tr>");

        List<DatabaseHelper.CashPayment> payments = db.getCashPayments(sellerId,
            sessionManager.getCurrentSession());
        double totalCashPaid = 0;

        for (DatabaseHelper.CashPayment p : payments) {
            html.append("<tr><td>").append(p.date).append("</td><td>")
                .append(String.format("%.2f", p.amount)).append("</td><td>")
                .append(p.notes != null ? p.notes : "-").append("</td></tr>");
            totalCashPaid += p.amount;
        }

        html.append("<tr class='total-row'><td>TOTAL PAID</td><td>")
            .append(String.format("%.2f", totalCashPaid)).append("</td><td>-</td></tr>");
        html.append("</table>");

        html.append("<div class='section-title'>Cash Received (From Seller)</div>");
        html.append("<table><tr><th>Date</th><th>Amount</th><th>Notes</th></tr>");

        List<DatabaseHelper.CashReceived> received = db.getCashReceived(sellerId,
            sessionManager.getCurrentSession());
        double totalCashReceived = 0;

        for (DatabaseHelper.CashReceived r : received) {
            html.append("<tr><td>").append(r.date).append("</td><td>")
                .append(String.format("%.2f", r.amount)).append("</td><td>")
                .append(r.notes != null ? r.notes : "-").append("</td></tr>");
            totalCashReceived += r.amount;
        }

        html.append("<tr class='total-row'><td>TOTAL RECEIVED</td><td>")
            .append(String.format("%.2f", totalCashReceived)).append("</td><td>-</td></tr>");
        html.append("</table>");

        double balance = totalAmount - totalCashPaid + totalCashReceived;
        html.append("<div class='summary'>");
        html.append("<h3>FINAL BALANCE</h3>");
        html.append("<p>Total Milk Amount: ").append(String.format("%.2f", totalAmount)).append("</p>");
        html.append("<p>Total Cash Paid: ").append(String.format("%.2f", totalCashPaid)).append("</p>");
        html.append("<p>Total Cash Received: ").append(String.format("%.2f", totalCashReceived)).append("</p>");

        if (balance > 0) {
            html.append("<p class='balance-positive'>NET BALANCE: +").append(String.format("%.2f", balance))
                .append(" (THEY OWE YOU)</p>");
        } else if (balance < 0) {
            html.append("<p class='balance-negative'>NET BALANCE: ").append(String.format("%.2f", balance))
                .append(" (YOU OWE THEM)</p>");
        } else {
            html.append("<p style='color:#666;font-weight:bold;'>NET BALANCE: 0.00 (SETTLED)</p>");
        }
        html.append("</div>");
    }

    private void generateAllSellersReport(StringBuilder html) {
        List<Seller> sellers = db.getAllSellers(sessionManager.getCurrentSession());

        html.append("<table><tr><th>Seller</th><th>Total Liters</th><th>Total Amount</th>")
            .append("<th>Cash Paid</th><th>Cash Received</th><th>Balance</th><th>Status</th></tr>");

        double grandTotalLiters = 0;
        double grandTotalAmount = 0;
        double grandTotalCashPaid = 0;
        double grandTotalCashReceived = 0;

        for (Seller s : sellers) {
            double liters = db.getTotalLiters(s.getId(), sessionManager.getCurrentSession());
            double amount = db.getTotalAmount(s.getId(), sessionManager.getCurrentSession());
            double cashPaid = db.getTotalCashPayments(s.getId(), sessionManager.getCurrentSession());
            double cashReceived = db.getTotalCashReceived(s.getId(), sessionManager.getCurrentSession());
            double balance = amount - cashPaid + cashReceived;

            grandTotalLiters += liters;
            grandTotalAmount += amount;
            grandTotalCashPaid += cashPaid;
            grandTotalCashReceived += cashReceived;

            html.append("<tr><td>").append(s.getSellerNumber()).append(" - ").append(s.getName()).append("</td><td>")
                .append(String.format("%.2f", liters)).append("</td><td>")
                .append(String.format("%.2f", amount)).append("</td><td>")
                .append(String.format("%.2f", cashPaid)).append("</td><td>")
                .append(String.format("%.2f", cashReceived)).append("</td><td>")
                .append(String.format("%.2f", balance)).append("</td><td>");

            if (Math.abs(balance) < 0.01) {
                html.append("<span style='color:#666'>SETTLED</span>");
            } else if (balance > 0) {
                html.append("<span style='color:#2E7D32;font-weight:bold;'>THEY OWE</span>");
            } else {
                html.append("<span style='color:#D32F2F;font-weight:bold;'>YOU OWE</span>");
            }
            html.append("</td></tr>");
        }

        html.append("<tr class='total-row'><td>GRAND TOTAL</td><td>")
            .append(String.format("%.2f", grandTotalLiters)).append("</td><td>")
            .append(String.format("%.2f", grandTotalAmount)).append("</td><td>")
            .append(String.format("%.2f", grandTotalCashPaid)).append("</td><td>")
            .append(String.format("%.2f", grandTotalCashReceived)).append("</td><td>")
            .append(String.format("%.2f", grandTotalAmount - grandTotalCashPaid + grandTotalCashReceived))
            .append("</td><td>-</td></tr>");
        html.append("</table>");
    }

    private void printReport() {
        PrintManager printManager = (PrintManager) getSystemService(PRINT_SERVICE);
        PrintDocumentAdapter adapter = webView.createPrintDocumentAdapter("MilkReport");
        printManager.print("Milk Report", adapter, new PrintAttributes.Builder().build());
    }

    private void shareReport() {
        webView.evaluateJavascript(
            "document.documentElement.outerHTML",
            value -> {
                String html = value.replace("\u003C", "<").replace("\"", "\"");
                android.content.Intent shareIntent = new android.content.Intent();
                shareIntent.setAction(android.content.Intent.ACTION_SEND);
                shareIntent.setType("text/html");
                shareIntent.putExtra(android.content.Intent.EXTRA_TEXT, html);
                startActivity(android.content.Intent.createChooser(shareIntent, "Share Report"));
            }
        );
    }
}
