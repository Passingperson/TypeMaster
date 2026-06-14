# ⌨️ TypeMaster - 打字练习器

![Java](https://img.shields.io/badge/Java-20-blue)
![License](https://img.shields.io/badge/License-MIT-green)

TypeMaster 是一款简洁优雅的打字练习工具，支持本地文件导入、网络随机名言、计时/不限时模式、错误高亮和实时统计。适合程序员、学生和任何希望提升打字速度与准确率的用户。

## ✨ 特性

- 📁 **文件导入** – 支持 UTF-8 编码的 .txt 文件
- 🌐 **网络随机名言** – 从 [Quotable API](https://api.quotable.io) 获取名言，网络故障时自动使用内置本地库（20+ 中英文混合）
- ⏱️ **双模式** – 练习模式（不限时正计时）/ 限时模式（可自定义倒计时）
- ❌ **实时错误高亮** – 错误字符显示为红色，允许继续输入
- 📊 **完整统计** – 正确率、已用/剩余时间、打字速度（字符/分钟）
- 🔄 **重试 & 下一段** – 轻松重置或切换文案
- 🎨 **美观界面** – Nimbus 外观 + 自定义配色与圆角按钮

## 🚀 快速开始

### 前置要求
- Java 20 或更高版本（也可在 Java 11+ 运行）

### 运行可执行 JAR
1. 从 [Releases](https://github.com/yourusername/TypeMaster/releases) 下载 `TypeMaster.jar`
2. 双击运行，或在终端执行：
   ```bash
   java -jar TypeMaster.jar