package com.dramaclips.shortdrama.reel.story.ui.home

import android.os.Bundle
import android.view.LayoutInflater
import android.view.ViewGroup
import com.b9default.ui.language.LanguageSettingActivity
import com.dramaclips.shortdrama.reel.story.base.BaseFragment
import com.dramaclips.shortdrama.reel.story.base.gone
import com.dramaclips.shortdrama.reel.story.base.tap
import com.dramaclips.shortdrama.reel.story.base.visible
import com.dramaclips.shortdrama.reel.story.model.LanguageModel
import com.dramaclips.shortdrama.reel.story.ui.about.AboutActivity
import com.dramaclips.shortdrama.reel.story.ui.language.LanguageActivityOld
import com.dramaclips.shortdrama.reel.story.util.InsertListManager
import com.dramaclips.shortdrama.reel.story.util.SharedPreUtils
import com.dramaclips.shortdrama.reel.story.util.SystemUtil
import com.dramaclips.shortdrama.reel.story.util.rateApp
import com.dramaclips.shortdrama.reel.story.util.shareApp
import com.dramaclips.shortdrama.reel.story.R
import com.dramaclips.shortdrama.reel.story.databinding.FragmentSettingBinding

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
            startNextActivity(LanguageSettingActivity::class.java, null)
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
        val isRated: Boolean = SharedPreUtils.Companion.getInstance().isRated(requireContext())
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
