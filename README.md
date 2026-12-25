# 流记 · FlowMoney

一款把记账和生活贴纸放在一起的 Android 应用。打开微信或支付宝的单笔付款详情，下拉控制中心点「记一笔」，核对金额、日期和商品说明，选好分类再保存。忘了拍照，也可以选一个品牌给当天的日历盖个章。

**[直接下载最新版 APK](https://github.com/Eeeeaasy/FlowMoney/releases/latest/download/FlowMoney.apk)** · [构建与测试](#构建与测试) · [隐私与数据](#隐私与数据) · [依赖清单](dependencies.json)

| 账单 | 消费热力图 | 贴纸日历 | 月度分享卡 |
|:---:|:---:|:---:|:---:|
| ![按天折叠的账单](docs/ledger-header-360.png) | ![每日支出](docs/assist-heat.png) | ![同日两杯](docs/brand-day.png) | ![分享卡样例](docs/share.png) |

以上为网页预览中的示例数据。安卓端首次安装不预填示例账单。

## 从一笔付款开始

1. 在「我的 → 快捷记账」添加控制中心磁贴。需要识别付款页时，再开启流记的无障碍服务。只用手动记账可以跳过这一步。
2. 在微信或支付宝打开一笔已完成的交易，点「记一笔」。核对识别内容，必要时修改金额、日期和分类。默认记支出，收入可自行选择。
3. 在「分析」查看月度热力图、同期开销和年度汇总。点有颜色的日期可以追溯到当天明细。
4. 在「贴纸」选品牌或拍照，关联当天支出。同一笔账单关联多张贴纸时，月度分享卡只统计一次金额。

周期账单到期后需要确认才会计入支出。标签可以批量整理，删除的账单在回收站保留 30 天。桌面小组件可显示今日和本月支出，点加号进入手动记账。

## 设计与实现

| 模块 | 实现 |
| --- | --- |
| 付款页识别 | Quick Settings Tile 触发，读取可见的非密码、非编辑节点。必要时对当前付款页面进行本地截图识别，结合版面、文本与数字形状解析字段。 |
| 账本 | Java、SQLite、WebView。账单与配置在同一个事务里更新，通过版本号防止旧页面覆盖新数据。 |
| 分类建议 | 依据本机历史记录，优先匹配同名商品，再比较规格和相似描述。没有明确多数时不预选。 |
| 贴纸 | ONNX Runtime Web、U²-Net P、Canvas 在本机生成贴纸，IndexedDB 存储图片，以账单 UID 关联。 |
| 展示与导出 | HTML、CSS 和 JavaScript 实现账单、分析、贴纸、个人设置。支持 JSON 备份、Excel 导出及 PNG 分享卡。 |

### 源码入口

- [Java 层](java/) 中的 Main 负责数据桥接，Quick、Receipt 负责付款页读取，LedgerWidget 负责桌面组件。
- [账单基础页面](bundle/assets/ledger.html) 和根目录的 preview-*.js、preview-*.css 共同生成最终界面。
- [贴纸模块](coffee/) 包含分割、日历、照片与表单逻辑。
- [preview.py](preview.py) 生成独立网页。[native-pages.py](native-pages.py) 移除网页模拟数据，接入安卓接口。修改基础页面时应同时验证两种构建。

## 快捷记账稳定模式

在「我的 → 快捷记账」中按需开启，默认关闭。允许通知后，常驻通知会显示付款页识别的连接状态。点通知或控制中心磁贴发起一次识别，可在通知栏或应用内关闭稳定模式。通知不显示账单内容。开启后可能增加耗电。

小米 / 澎湃 OS 用户可在应用信息中允许通知，将省电策略设为「无限制」，并在系统设置中搜索「后台自启动」允许流记。不同版本菜单名称可能不同。

如果显示「已开启 · 未连接」，请停留在详情页，点击后最多等待 8 秒。系统在此期间重新绑定即可继续识别。系统强行停止应用、重启设备或关闭授权后，可能需要手动重新开启。稳定模式不能替代无障碍授权。

## 安装最新自动构建

[直接下载 FlowMoney.apk](https://github.com/Eeeeaasy/FlowMoney/releases/latest/download/FlowMoney.apk)，也可以在 [Releases](https://github.com/Eeeeaasy/FlowMoney/releases) 里选择历史构建。该包沿用 v0.25 签名，安装前建议备份。请勿使用临时签名的 flowmoney-ci-debug 覆盖安装，也无需卸载旧版。

## 构建与测试

### 网页预览

使用 Python 3.10 及以上版本，在仓库根目录运行以下命令。首次构建会下载依赖并校验 SHA-256，之后可复用本地缓存。

~~~shell
python -X utf8 prepare.py
~~~

用 Chrome 或 Edge 打开生成的 Flow-preview.html。预览数据与手机相互独立。浏览器摄像头不可用时可改用选图。

### Android 调试包

在 Windows 上准备 PowerShell 7、Python 3.10+、完整 JDK 17 或 21、Android SDK Platform 35 和 Build Tools 35.0.0。设置 JAVA_HOME 和 ANDROID_HOME，确保 java、javac、jar、keytool 均可执行。

~~~powershell
./build.ps1
~~~

SDK 目录不同可传入 -Platform 指向 android.jar，-Tools 指向 Build Tools 目录。产物为 output/FlowMoney-debug.apk。脚本会生成仅用于本地调试的密钥，密钥和构建产物均不进入版本控制。自行构建的包与已发布测试包签名不同，无法直接覆盖安装。请先完整备份，勿直接卸载有数据的版本。

### 回归测试

安装 JDK 17 和 Python 后，可离线执行核心检查。

```powershell
python -X utf8 tests/check.py
```

该命令会运行识别请求生命周期测试、微信与支付宝合成文本测试、临时 SQLite 兼容性和回滚测试。结果中的字段命中数只反映固定文本样本。详见[稳定性验证说明](docs/STABILITY.md)。

使用 Node.js 22+ 和 Chrome。若 Chrome 不在 Windows 默认目录，设置 CHROME_PATH 为可执行文件路径。先完成网页预览构建。

~~~powershell
node tests/run.cjs assist
node tests/run.cjs controls
node tests/run.cjs extras
node tests/run.cjs book
node tests/run.cjs link
node tests/run.cjs qa
~~~

Android 构建后可再执行以下命令，对 APK 内的网页及模拟桥接进行测试。

~~~powershell
python -X utf8 qa-native.py
node tests/run.cjs native
~~~

[真机验收清单](docs/DEVICE.md) 覆盖后台重连、微信与支付宝、相机、小组件和升级。浏览器测试不能替代这些检查。

## 隐私与数据

- 点击快捷入口才发起付款页识别。安卓清单未声明联网权限。无障碍授权范围较广，不使用识别时可关闭。
- 账本在应用私有目录，贴纸在本机 WebView 存储。自动副本仅保留上一次保存前的账本，未包含贴纸，清空数据或卸载后无法依靠它恢复。
- 在「我的 → 数据管理」导出完整备份。导出文件未加密，可能包含隐藏收入、头像、回收站和贴纸，请妥善保存。桌面组件会显示金额。
- 分享卡可选择是否显示关联支出，保存前请核对图片内容。反馈识别错误时请遮挡姓名、订单号、卡号等信息。

## 版本与限制

v0.25 为测试版。最低 Android 8，截图辅助识别需要 Android 11 或更高版本。部分付款页面可能限制读取或截图，系统也可能回收无障碍服务。识别结果需要人工核对。部分品牌使用示意图标，商标归各自权利人所有。

第三方组件及来源见 [THIRD_PARTY.md](THIRD_PARTY.md)。本仓库未指定对外开源许可。
