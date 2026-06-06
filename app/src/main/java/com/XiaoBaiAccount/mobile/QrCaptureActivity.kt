package com.XiaoBaiAccount.mobile

import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import androidx.core.view.WindowCompat
import com.journeyapps.barcodescanner.CaptureActivity
import com.journeyapps.barcodescanner.DecoratedBarcodeView

class QrCaptureActivity : CaptureActivity() {
    private var torchOn = false
    private lateinit var barcodeView: DecoratedBarcodeView
    private lateinit var torchButton: LinearLayout
    private lateinit var torchIcon: ImageView

    override fun initializeContent(): DecoratedBarcodeView {
        setContentView(R.layout.activity_qr_capture)
        barcodeView = findViewById(R.id.zxing_barcode_scanner)
        torchButton = findViewById(R.id.qr_torch_button)
        torchIcon = findViewById(R.id.qr_torch_icon)

        findViewById<View>(R.id.qr_back_button).setOnClickListener { finish() }
        torchButton.setOnClickListener { toggleTorch() }
        return barcodeView
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
    }

    private fun toggleTorch() {
        torchOn = !torchOn
        if (torchOn) {
            barcodeView.setTorchOn()
            torchIcon.setImageResource(R.drawable.ic_flashlight_on)
            torchButton.alpha = 1f
        } else {
            barcodeView.setTorchOff()
            torchIcon.setImageResource(R.drawable.ic_flashlight_off)
            torchButton.alpha = 0.82f
        }
    }
}
