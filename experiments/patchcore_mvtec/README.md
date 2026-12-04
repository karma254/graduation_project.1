# PatchCore：MVTec AD `metal_nut` 基线

本实验把项目现有的图像规则检测作为后续对照，先独立复现一个**只用正常图像建立特征库**的视觉异常检测基线。当前脚本使用 Anomalib 的 PatchCore 实现与 `resnet18` 骨干网络，适配本机 8 GB 内存及 GTX 1060 6 GB 的资源条件；它不是原论文的宽 ResNet 配置。脚本只产生离线实验结果，暂不接入 Spring Boot 页面。

## 数据来源与边界

从 [MVTec AD 官方页面](https://www.mvtec.com/research-teaching/datasets/mvtec-ad) 获取数据并遵守其非商业许可。当前实测使用的固定版本公开镜像及其许可核查、数据审查结果见 [RESULTS.md](RESULTS.md)。将 `metal_nut` 放在仓库的 `datasets/MVTecAD/metal_nut` 下，目录应包含：

```text
datasets/MVTecAD/metal_nut/
  train/good/*.png
  test/good/*.png
  test/<defect>/*.png
  ground_truth/<defect>/*_mask.png
```

官方 `metal_nut` 划分为 220 张正常训练图、22 张正常测试图、93 张异常测试图。数据目录被 `.gitignore` 排除；脚本会在训练前检查图片可读性、划分数量和每张异常图的掩码。它不会把缺少数据时的合成图片当作实验结果。

这些图片代表工业零部件外观缺陷，不能证明模型能够诊断离心泵、空压机或数控机床的运行故障。

## 环境（PowerShell，Python 3.11）

在仓库根目录执行：

```powershell
python -m venv .venv-patchcore
.\.venv-patchcore\Scripts\python.exe -m pip install --upgrade pip
.\.venv-patchcore\Scripts\python.exe -m pip install wheel
.\.venv-patchcore\Scripts\python.exe -m pip install torch==2.6.0 torchvision==0.21.0 --index-url https://download.pytorch.org/whl/cpu
.\.venv-patchcore\Scripts\python.exe -m pip install FrEIA==0.2 --no-build-isolation
.\.venv-patchcore\Scripts\python.exe -m pip install -r experiments\patchcore_mvtec\requirements.txt
```

依赖固定 Anomalib 2.5.1 与 CPU 版 PyTorch 2.6.0，以便先验证完整流程。先装 FrEIA 可避免其隔离构建重复下载大型依赖。第一次运行需要下载预训练 ResNet18 权重；运行前确保网络可用。日后可以在兼容的 CUDA 环境中安装相应 PyTorch 版本，再传 `--device gpu`。在 GTX 1060 上使用 CUDA 前要先确认当前 PyTorch 构建支持该显卡。

## 数据审查与运行

```powershell
.\.venv-patchcore\Scripts\python.exe experiments\patchcore_mvtec\audit_mvtec.py --data-root datasets\MVTecAD
.\.venv-patchcore\Scripts\python.exe experiments\patchcore_mvtec\run_experiment.py --data-root datasets\MVTecAD --device cpu
```

若数据尚未下载，可先运行 `.\.venv-patchcore\Scripts\python.exe experiments\patchcore_mvtec\smoke_test.py` 检查训练、保存、预测和指标导出接口。它使用临时合成图，不产生可引用的实验结果。

输出保存在 `experiments/patchcore_mvtec/runs/metal_nut-<UTC时间>/`：

- `dataset_manifest.json`：数据数量、缺陷类别和文件大小签名；
- `config.json`、`patchcore.ckpt`：实验配置与特征库模型；
- `calibration.json`：从正常训练集留出的 20% 验证图像计算出的第 99 百分位阈值；
- `predictions.csv`：逐图分数、真实标签和阈值判定；
- `metrics.json`：图像 AUROC/AP、阈值下的精确率/召回率/F1、混淆矩阵、像素 AUROC/AP；
- `maps/*.npy`：全部测试图的原始异常图；`overlays/*.png`：各取部分正常和异常测试图生成展示叠图，默认共 12 张，可用 `--overlays` 调整数量。

## 实验口径

`train/good` 的 80% 用于建立 PatchCore 特征库，另外 20% 只用于正常分数阈值校准。`test/` 仅用于最后一次评估；测试缺陷掩码只用于像素级指标。图像被缩放到 256×256，掩码使用最近邻缩放到异常图分辨率。叠图颜色按**每张图片单独**缩放，仅用于查看位置，不能跨图比较颜色深浅；指标使用未经叠图归一化的异常分数与异常图。

由于骨干网络、输入分辨率和阈值策略与论文实验并非完全相同，应将结果称为“PatchCore 轻量基线复现”，不能直接声称复现了论文表格中的数值。没有 `metrics.json` 前，README 和简历中都不要填写检测指标。

## 本地推理与页面联调

真实实验完成后，启动本地 FastAPI 服务（下面使用 256×256 运行记录）：

```powershell
.\.venv-patchcore\Scripts\python.exe experiments\patchcore_mvtec\inference_api.py --run-dir experiments\patchcore_mvtec\runs\metal_nut-20261008T145413Z --port 8010
```

服务只绑定 `127.0.0.1`。Spring Boot 的 `/api/patchcore-demo/detect` 代理图片上传；**当前单页应用**的 `http://127.0.0.1:9636/index#/image` 中，“PatchCore 零件外观质检”区域显示原图、异常分数、正常集阈值和热力图。它与设备照片规则检测分开，输入应是金属螺母照片。服务健康检查为 `http://127.0.0.1:8010/health`。若不启动推理服务，页面会明确提示模型不可用，原有规则检测仍可使用。旧地址 `/image-anomaly` 仅作跳转。
