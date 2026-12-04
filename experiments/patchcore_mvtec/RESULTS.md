# PatchCore `metal_nut` 实测记录（2026-10-08）

## 数据与实验口径

- 数据：MVTec AD `metal_nut`，220 张正常训练图、22 张正常测试图、93 张异常测试图；四类缺陷分别为 bent 25、color 22、flip 23、scratch 23。全部图片和 93 张缺陷掩码通过可读性检查。
- 下载来源：公开镜像 [MSherbinii/mvtec-ad-metal-nut](https://huggingface.co/datasets/MSherbinii/mvtec-ad-metal-nut/tree/8db7371c35a94709cbb3e69ac69f80d2716e2f8a/metal_nut)，固定提交 `8db7371c35a94709cbb3e69ac69f80d2716e2f8a`。镜像内 `readme.txt` 和 `license.txt` 保留了 MVTec 的 CC BY-NC-SA 4.0 非商业许可；镜像页面的 `MIT` 标签与原始数据许可不符，应按 [MVTec 官方许可](https://www.mvtec.com/research-teaching/datasets/mvtec-ad) 使用。本次没有拿到官方完整压缩包的 SHA-256 校验，因此只能确认目录、数量、文件可读性与固定镜像版本，不能声称逐字节等同官方压缩包。
- 文件路径与大小签名（审查脚本生成）：`531e09990b29554455c4f86e7947115075b8d46d21d0498dd29f45ca546d0a36`。
- 模型：Anomalib 2.5.1 的 PatchCore，ImageNet 预训练 ResNet18 的 `layer2`/`layer3`，coreset 比例 0.01，9 个近邻；CPU，随机种子 42。
- 划分：从 `train/good` 留出 20% 正常样本校准第 99 百分位阈值；官方 `test/` 仅在模型和阈值固定后评估。像素指标按异常图分辨率缩放真实掩码后计算。

## 单次运行结果

| 输入尺寸 | 图像 AUROC | 图像 AP | 像素 AUROC | 像素 AP | 阈值 | TN / FP / FN / TP | 图像 F1 |
| --- | ---: | ---: | ---: | ---: | ---: | --- | ---: |
| 128×128 | 0.9321 | 0.9852 | 0.9761 | 0.8370 | 14.4996 | 22 / 0 / 27 / 66 | 0.8302 |
| 256×256 | 0.9990 | 0.9998 | 0.9824 | 0.8527 | 13.7906 | 21 / 1 / 1 / 92 | 0.9892 |

完整产物在 `runs/metal_nut-20261008T145308Z/`（128）和 `runs/metal_nut-20261008T145413Z/`（256），包括配置、数据审查清单、校准阈值、权重、逐图分数、指标和每张测试图的原始异常图。`runs/` 被 Git 忽略，不应提交权重和数据集。

在 128×128 配置下，27 张漏检分布为 bent 11、color 7、scratch 9；flip 0。256×256 配置下只有 `test/scratch/000.png` 漏检（分数 13.5709），以及 `test/good/016.png` 误报（分数 13.8065）；两张图的分数都接近阈值 13.7906。这个对照支持“更高分辨率改善本类别的图像检测”这一有限结论，不足以证明对所有类别、真实设备照片或不同随机种子同样有效。

## 可复核命令

在仓库根目录运行：

```powershell
.\.venv-patchcore\Scripts\python.exe experiments\patchcore_mvtec\audit_mvtec.py --data-root datasets\MVTecAD
.\.venv-patchcore\Scripts\python.exe experiments\patchcore_mvtec\run_experiment.py --data-root datasets\MVTecAD --device cpu --image-size 128
.\.venv-patchcore\Scripts\python.exe experiments\patchcore_mvtec\run_experiment.py --data-root datasets\MVTecAD --device cpu --image-size 256
```

这些是单类别、单种子、固定参数的结果。简历中应写明 `metal_nut` 与 256×256 配置；不能把图像 AUROC 0.9990 写成整个工业设备系统的故障诊断准确率。

## 第三阶段接入验证

本地 FastAPI 加载 256×256 运行的 `patchcore.ckpt`，只在 `127.0.0.1:8010` 提供 `/health` 和 `/predict`。Spring Boot 的 `/api/patchcore-demo/detect` 作为同源代理，现用毛玻璃单页应用的 `/index#/image` 页面新增单独的零件质检区域；旧 `/image-anomaly` 地址跳转到该页面。在线模型对 `test/good/016.png` 的分数为 13.806466，离线记录为 13.806468，差异约 0.000002；代理分别用 `test/good/000.png` 和 `test/flip/000.png` 验证了正常和异常响应及热力图字段。Java 代理独立测试和 Maven 编译通过。

可用于简历的准确表述：基于 Anomalib PatchCore 实现 MVTec AD `metal_nut` 单类别无监督外观缺陷检测，设计正常样本留出校准与逐图审计流程；在 256×256、单种子测试中取得图像 AUROC 99.90%、像素 AUROC 98.24%，并通过 FastAPI 与 Spring Boot 接入热力图展示。需要同时说明使用了现成算法实现，核心个人工作是实验设计、评估、误差分析和系统集成。
