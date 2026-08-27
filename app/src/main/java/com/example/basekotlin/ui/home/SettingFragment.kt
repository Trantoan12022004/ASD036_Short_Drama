package com.example.basekotlin.ui.home

import android.os.Bundle
import android.view.LayoutInflater
import android.view.ViewGroup
import com.example.basekotlin.R
import com.example.basekotlin.base.BaseFragment
import com.example.basekotlin.base.gone
import com.example.basekotlin.base.tap
import com.example.basekotlin.base.visible
import com.example.basekotlin.databinding.FragmentSettingBinding
import com.example.basekotlin.model.LanguageModel
import com.example.basekotlin.ui.about.AboutActivity
import com.example.basekotlin.ui.language.LanguageActivity
import com.example.basekotlin.util.InsertListManager
import com.example.basekotlin.util.SharedPreUtils
import com.example.basekotlin.util.SystemUtil
import com.example.basekotlin.util.rateApp
import com.example.basekotlin.util.shareApp

class SettingFragment : BaseFragment<FragmentSettingBinding>() {

    override fun setBinding(
        inflater: LayoutInflater?,
        container: ViewGroup?,
        saveInstanceState: Bundle?
    ): FragmentSettingBinding {
        return FragmentSettingBinding.inflate(inflater!!, container, false)
    }

    override fun getData() {
        // Cập nhật thông tin dữ liệu cho màn hình cài đặt
        updateSettingData()
    }

    override fun onResume() {
        super.onResume()
        // Cập nhật lại dữ liệu khi người dùng quay lại từ màn hình khác (ví dụ: đổi ngôn ngữ)
        updateSettingData()
    }

    override fun initView() {
        // Cấu hình tiêu đề Toolbar
        binding.viewTop.tvToolBar.text = getString(R.string.settings)

        // Ẩn nút check bên phải
        binding.viewTop.ivRight.gone()

        // Ẩn nút back bên trái vì đây là màn hình tab chính
        binding.viewTop.ivLeft.gone()
    }

    override fun bindView() {
        // Xử lý click chọn ngôn ngữ
        binding.btnLanguage.tap {
            startNextActivity(LanguageActivity::class.java, null)
        }

        // Xử lý click chia sẻ ứng dụng
        binding.btnShare.tap {
            requireActivity().shareApp()
        }

        // Xử lý click đánh giá ứng dụng
        binding.btnRateUs.tap {
            requireActivity().rateApp(binding.btnRateUs)
        }

        // Xử lý click chuyển sang màn hình About
        binding.btnAbout.tap {
            startNextActivity(AboutActivity::class.java, null)
        }
    }

    private fun updateSettingData() {
        // Lấy mã ngôn ngữ đã lưu
        val codeLang: String = SystemUtil.getPreLanguage(requireContext())

        // Lấy danh sách ngôn ngữ được hỗ trợ
        val listLanguage: List<LanguageModel> = InsertListManager.getListLanguage(requireContext())

        // Tìm kiếm tên ngôn ngữ tương ứng
        val currentLanguage: LanguageModel? = listLanguage.find { item ->
            item.code == codeLang
        }

        if (currentLanguage != null) {
            binding.tvLang.text = currentLanguage.name
        } else {
            binding.tvLang.text = ""
        }

        // Kiểm tra trạng thái đã đánh giá ứng dụng chưa
        val isRated: Boolean = SharedPreUtils.getInstance().isRated(requireContext())
        if (isRated) {
            // Ẩn nút rate và đường viền phân cách nếu đã đánh giá
            binding.btnRateUs.gone()
            binding.viewRateUs.gone()
        } else {
            binding.btnRateUs.visible()
            binding.viewRateUs.visible()
        }
    }
}
