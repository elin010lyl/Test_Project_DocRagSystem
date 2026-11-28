# -*- coding: utf-8 -*-
# 生成 pptx 测试语料（M4 POI 解析验证用）
from pptx import Presentation
from pptx.util import Pt

prs = Presentation()

# 第1页：章标题页
s1 = prs.slides.add_slide(prs.slide_layouts[0])
s1.shapes.title.text = "第6章 查找算法"
s1.placeholders[1].text = "数据结构 课程资料"

# 第2页：顺序查找与二分查找
s2 = prs.slides.add_slide(prs.slide_layouts[1])
s2.shapes.title.text = "6.1 顺序查找与二分查找"
body = s2.placeholders[1].text_frame
body.text = "顺序查找从表头开始逐个比较，时间复杂度 O(n)，对表无序性无要求。"
p = body.add_paragraph()
p.text = "二分查找要求表有序，每次将查找区间缩小一半，时间复杂度 O(log n)。"
p = body.add_paragraph()
p.text = "二分查找mid = (low + high) / 2，比较目标与mid元素后收缩区间。"

# 第3页：二叉排序树
s3 = prs.slides.add_slide(prs.slide_layouts[1])
s3.shapes.title.text = "6.2 二叉排序树"
body = s3.placeholders[1].text_frame
body.text = "二叉排序树（BST）：左子树所有结点值小于根，右子树所有结点值大于根。"
p = body.add_paragraph()
p.text = "BST 的中序遍历得到递增有序序列。"
p = body.add_paragraph()
p.text = "查找、插入的平均时间复杂度为 O(log n)，最坏（有序插入退化为链）为 O(n)。"

prs.save(r"C:\Users\Administrator\Desktop\doc-rag-system-workspace\doc-rag-system\test-corpus-build\search.pptx")
print("OK")
