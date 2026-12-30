package org.andishkadeh.bookstudio;
import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.print.PrintManager;
import android.util.Base64;
import android.webkit.JavascriptInterface;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
public class MainActivity extends Activity {
    private WebView web;
    private ValueCallback<Uri[]> picker;
    private byte[] pending;
    private static final int SAVE=101, PICK=102;
    private static final Set<String> HOSTS=new HashSet<>(Arrays.asList("chatgpt.com","claude.ai","gemini.google.com","chat.deepseek.com","chat.qwen.ai","grok.com","copilot.microsoft.com","docs.google.com"));
    @Override public void onCreate(Bundle b){super.onCreate(b);web=new WebView(this);setContentView(web);web.getSettings().setJavaScriptEnabled(true);web.getSettings().setDomStorageEnabled(true);web.getSettings().setAllowFileAccess(false);web.getSettings().setAllowContentAccess(true);web.getSettings().setAllowFileAccessFromFileURLs(false);web.getSettings().setAllowUniversalAccessFromFileURLs(false);web.addJavascriptInterface(new Bridge(),"StudioAndroid");web.setWebViewClient(new WebViewClient(){@Override public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest r){return !r.getUrl().toString().equals("file:///android_asset/index.html");}});web.setWebChromeClient(new WebChromeClient(){@Override public boolean onShowFileChooser(WebView v,ValueCallback<Uri[]> cb,FileChooserParams p){if(picker!=null)picker.onReceiveValue(null);picker=cb;try{startActivityForResult(p.createIntent(),PICK);}catch(Exception e){picker.onReceiveValue(null);picker=null;}return true;}});web.loadUrl("file:///android_asset/index.html");}
    private void toast(String s){Toast.makeText(this,s,Toast.LENGTH_SHORT).show();}
    private void save(String name,byte[] data,String mime){runOnUiThread(()->{if(pending!=null){toast("یک ذخیره در حال انجام است");return;}pending=data;Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT).setType(mime).addCategory(Intent.CATEGORY_OPENABLE).putExtra(Intent.EXTRA_TITLE,name);try{startActivityForResult(i,SAVE);}catch(Exception e){pending=null;toast("ذخیره ممکن نیست");}});}
    public final class Bridge {
        @JavascriptInterface public void copy(String text){runOnUiThread(()->{ClipboardManager c=(ClipboardManager)getSystemService(Context.CLIPBOARD_SERVICE);c.setPrimaryClip(ClipData.newPlainText("اندیشکده",text));});}
        @JavascriptInterface public void openService(String url){runOnUiThread(()->{Uri u=Uri.parse(url);if(!"https".equals(u.getScheme())||!HOSTS.contains(u.getHost()))return;try{startActivity(new Intent(Intent.ACTION_VIEW,u));}catch(Exception e){toast("مرورگر در دسترس نیست");}});}
        @JavascriptInterface public void saveText(String name,String text,String mime){save(name,text.getBytes(StandardCharsets.UTF_8),mime);}
        @JavascriptInterface public void saveBinary(String name,String data,String mime){try{save(name,Base64.decode(data,Base64.DEFAULT),mime);}catch(Exception e){runOnUiThread(()->toast("فایل ذخیره نشد"));}}
        @JavascriptInterface public void saveImage(String name,String data){try{save(name,Base64.decode(data,Base64.DEFAULT),"image/png");}catch(Exception e){runOnUiThread(()->toast("تصویر ذخیره نشد"));}}
        @JavascriptInterface public void printBook(){runOnUiThread(()->{PrintManager p=(PrintManager)getSystemService(Context.PRINT_SERVICE);p.print("Andishkadeh Book",web.createPrintDocumentAdapter("Andishkadeh Book"),null);});}
    }
    @Override protected void onActivityResult(int request,int result,Intent data){super.onActivityResult(request,result,data);if(request==PICK&&picker!=null){picker.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(result,data));picker=null;}if(request==SAVE){byte[] bytes=pending;pending=null;if(result==RESULT_OK&&data!=null&&data.getData()!=null&&bytes!=null){try(OutputStream o=getContentResolver().openOutputStream(data.getData())){if(o==null)throw new Exception();o.write(bytes);toast("ذخیره شد");}catch(Exception e){toast("ذخیره نشد");}}}}
}
