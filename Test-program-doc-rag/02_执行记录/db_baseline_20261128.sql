-- MySQL dump 10.13  Distrib 5.7.44, for Win64 (x86_64)
--
-- Host: localhost    Database: doc_rag_system
-- ------------------------------------------------------
-- Server version	5.7.44-log

/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!40101 SET NAMES utf8 */;
/*!40103 SET @OLD_TIME_ZONE=@@TIME_ZONE */;
/*!40103 SET TIME_ZONE='+00:00' */;
/*!40014 SET @OLD_UNIQUE_CHECKS=@@UNIQUE_CHECKS, UNIQUE_CHECKS=0 */;
/*!40014 SET @OLD_FOREIGN_KEY_CHECKS=@@FOREIGN_KEY_CHECKS, FOREIGN_KEY_CHECKS=0 */;
/*!40101 SET @OLD_SQL_MODE=@@SQL_MODE, SQL_MODE='NO_AUTO_VALUE_ON_ZERO' */;
/*!40111 SET @OLD_SQL_NOTES=@@SQL_NOTES, SQL_NOTES=0 */;

--
-- Table structure for table `audit_log`
--

DROP TABLE IF EXISTS `audit_log`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `audit_log` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `operator_id` bigint(20) DEFAULT NULL COMMENT '操作人（系统动作为 NULL）',
  `action` varchar(50) NOT NULL COMMENT '提交审核/审核通过/审核驳回/下架/重新上架/逻辑删除/重试解析/解析成功/解析失败/复核反馈',
  `target_type` varchar(30) NOT NULL COMMENT 'document / feedback',
  `target_id` bigint(20) NOT NULL COMMENT '目标对象 id',
  `detail` varchar(500) DEFAULT NULL COMMENT '结论或原因（如驳回原因）',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '操作时间',
  PRIMARY KEY (`id`),
  KEY `idx_audit_action` (`action`),
  KEY `idx_audit_target` (`target_type`,`target_id`),
  KEY `fk_audit_operator` (`operator_id`),
  CONSTRAINT `fk_audit_operator` FOREIGN KEY (`operator_id`) REFERENCES `user` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=28 DEFAULT CHARSET=utf8mb4 COMMENT='关键操作审计留痕表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `audit_log`
--

LOCK TABLES `audit_log` WRITE;
/*!40000 ALTER TABLE `audit_log` DISABLE KEYS */;
INSERT INTO `audit_log` VALUES (1,1,'提交审核','document',1,NULL,'2026-10-24 17:26:50'),(2,2,'审核驳回','document',1,'章节顺序需要调整，请重排后重传','2026-10-24 17:26:50'),(3,1,'提交审核','document',1,'修改重传（新版本覆盖旧版本）','2026-10-24 17:27:01'),(4,2,'审核通过','document',1,'解析开始（异步解析 M4 接入）','2026-10-24 17:27:02'),(5,2,'逻辑删除','document',1,NULL,'2026-10-24 17:27:02'),(6,1,'提交审核','document',2,NULL,'2026-10-24 17:28:59'),(7,1,'提交审核','document',3,NULL,'2026-10-24 18:20:10'),(8,2,'审核驳回','document',3,'示例代码缺少图示，建议补充','2026-10-24 18:20:10'),(9,1,'提交审核','document',3,'修改重传（新版本覆盖旧版本）','2026-10-24 18:20:10'),(10,2,'审核通过','document',3,'解析开始（异步解析 M4 接入）','2026-10-24 18:20:10'),(11,2,'逻辑删除','document',3,NULL,'2026-10-24 18:20:10'),(12,1,'提交审核','document',4,NULL,'2026-11-20 21:01:44'),(13,1,'提交审核','document',5,NULL,'2026-11-20 21:01:45'),(14,1,'提交审核','document',6,NULL,'2026-11-20 21:01:45'),(15,1,'提交审核','document',7,NULL,'2026-11-20 21:01:45'),(16,1,'提交审核','document',8,NULL,'2026-11-20 21:01:45'),(17,1,'提交审核','document',9,NULL,'2026-11-20 21:01:45'),(18,2,'逻辑删除','document',2,NULL,'2026-11-20 21:01:59'),(19,2,'审核通过','document',4,'异步解析已触发','2026-11-20 21:01:59'),(20,2,'审核通过','document',5,'异步解析已触发','2026-11-20 21:01:59'),(21,2,'审核通过','document',6,'异步解析已触发','2026-11-20 21:01:59'),(22,2,'审核通过','document',7,'异步解析已触发','2026-11-20 21:01:59'),(23,2,'审核驳回','document',9,'内容不完整，正文仅有一页，缺少章节小结与练习题，请补充后重新提交。','2026-11-20 21:01:59'),(24,NULL,'解析成功','document',4,'共 10 个片段','2026-11-20 21:02:00'),(25,NULL,'解析成功','document',5,'共 7 个片段','2026-11-20 21:02:01'),(26,NULL,'解析成功','document',6,'共 4 个片段','2026-11-20 21:02:01'),(27,NULL,'解析成功','document',7,'共 3 个片段','2026-11-20 21:02:02');
/*!40000 ALTER TABLE `audit_log` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `doc_segment`
--

DROP TABLE IF EXISTS `doc_segment`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `doc_segment` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `document_id` bigint(20) NOT NULL COMMENT '所属文档',
  `seq` int(11) NOT NULL COMMENT '文档内段序（从 1 起）',
  `location` varchar(100) NOT NULL COMMENT '定位展示（如"4.1节""第3章-2段"）',
  `content` text NOT NULL COMMENT '片段正文（检索与生成依据）',
  `token_count` int(11) DEFAULT NULL COMMENT '片段 token 数（分段调参记录）',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '入库时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_seg_doc_seq` (`document_id`,`seq`),
  CONSTRAINT `fk_seg_document` FOREIGN KEY (`document_id`) REFERENCES `document` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=25 DEFAULT CHARSET=utf8mb4 COMMENT='解析分段与定位表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `doc_segment`
--

LOCK TABLES `doc_segment` WRITE;
/*!40000 ALTER TABLE `doc_segment` DISABLE KEYS */;
INSERT INTO `doc_segment` VALUES (1,4,1,'3.1 栈的定义与特性','栈是一种只能在一端进行插入或删除操作的线性表。栈的特性是后进先出（LIFO，Last In First Out），最后入栈的元素最先被弹出。允许插入和删除的一端称为栈顶（top），另一端称为栈底（bottom）。',106,'2026-11-20 21:02:00'),(2,4,2,'3.1 栈的定义与特性','栈的基本操作包括：入栈（push）将元素压入栈顶；出栈（pop）将栈顶元素弹出；取栈顶元素（peek）只读取栈顶元素但不弹出；判断栈是否为空（isEmpty）。',80,'2026-11-20 21:02:00'),(3,4,3,'3.2 栈的顺序存储与链式存储','栈的顺序存储使用数组实现，用一个整型变量 top 记录栈顶下标，入栈和出栈的时间复杂度均为 O(1)。顺序栈需要预先分配存储空间，栈满时需要扩容。',73,'2026-11-20 21:02:00'),(4,4,4,'3.2 栈的顺序存储与链式存储','栈的链式存储使用单链表实现，头结点作为栈顶，入栈和出栈采用头插法，时间复杂度均为 O(1)，不需要预先分配空间。',56,'2026-11-20 21:02:00'),(5,4,5,'3.3 队列的定义与特性','队列是一种只允许在一端插入、另一端删除的线性表。队列的特性是先进先出（FIFO，First In First Out），最先入队的元素最先出队。允许插入的一端称为队尾（rear），允许删除的一端称为队头（front）。',109,'2026-11-20 21:02:00'),(6,4,6,'3.3 队列的定义与特性','队列的基本操作包括：入队（enqueue）在队尾插入元素；出队（dequeue）从队头删除元素；取队头元素（getFront）；判断队列是否为空。',73,'2026-11-20 21:02:00'),(7,4,7,'3.4 循环队列','顺序队列存在\"假溢出\"问题：出队后队头空间无法再利用。循环队列将存储空间首尾相连成环，通过取模运算（rear+1）% capacity 计算队尾后继位置，解决假溢出。',83,'2026-11-20 21:02:00'),(8,4,8,'3.4 循环队列','循环队列中为了区分队空与队满，通常牺牲一个存储单元：队空条件为 front == rear，队满条件为 (rear+1) % capacity == front。',81,'2026-11-20 21:02:00'),(9,4,9,'3.5 栈与队列的典型应用','栈的典型应用包括：括号匹配、表达式求值、函数调用栈、深度优先搜索（DFS）与递归的非递归实现。',47,'2026-11-20 21:02:00'),(10,4,10,'3.5 栈与队列的典型应用','队列的典型应用包括：广度优先搜索（BFS）、任务调度、缓冲区管理、打印任务排队。',40,'2026-11-20 21:02:00'),(11,5,1,'4.1 图的基本概念','图（Graph）由顶点集 V 和边集 E 组成，记作 G=(V,E)。边没有方向的图称为无向图，边有方向的图称为有向图。若任意两个顶点之间都有边相连，则称为完全图。',82,'2026-11-20 21:02:01'),(12,5,2,'4.1 图的基本概念','图的存储结构主要有两种：邻接矩阵用二维数组表示顶点间邻接关系，空间复杂度为 O(n²)，适合稠密图；邻接表为每个顶点维护一个边链表，空间复杂度为 O(n+e)，适合稀疏图。',86,'2026-11-20 21:02:01'),(13,5,3,'4.2 深度优先遍历','深度优先遍历（DFS，Depth First Search）从起始顶点出发，访问相邻未访问顶点并不断深入，直到无路可走再回溯。DFS 可以借助栈或递归实现。',78,'2026-11-20 21:02:01'),(14,5,4,'4.2 深度优先遍历','从 v 出发进行深度优先遍历的基本步骤：访问顶点 v 并标记已访问；依次检查 v 的每个未访问邻接点 w，从 w 出发继续深度优先遍历。',68,'2026-11-20 21:02:01'),(15,5,5,'4.3 广度优先遍历','广度优先遍历（BFS，Breadth First Search）从起始顶点出发，先访问其所有未访问邻接点，再逐层向外扩展。BFS 需要借助队列实现：顶点出队时将其所有未访问邻接点依次入队。',94,'2026-11-20 21:02:01'),(16,5,6,'4.4 图遍历的时间复杂度','无论深度优先还是广度优先，图遍历都只访问每个顶点一次、检查每条边一次。使用邻接矩阵存储时，遍历的时间复杂度为 O(n²)；使用邻接表存储时，时间复杂度为 O(n+e)，其中 n 为顶点数、e 为边数。',100,'2026-11-20 21:02:01'),(17,5,7,'4.5 最小生成树与最短路径','最小生成树的常见算法有 Prim 算法和 Kruskal 算法，都基于贪心策略，适用于带权无向连通图。单源最短路径的常用算法是 Dijkstra 算法，它不能处理带负权边的图。',88,'2026-11-20 21:02:01'),(18,6,1,'第5章 排序算法','排序是将一组数据按照某种规则重新排列的过程。评价排序算法的两个重要指标是时间复杂度与稳定性：稳定性指排序后相等元素的相对先后顺序保持不变。',69,'2026-11-20 21:02:01'),(19,6,2,'5.1 冒泡排序','冒泡排序（Bubble Sort）重复走访待排序序列，依次比较相邻两个元素，若逆序则交换，每一趟将当前未排序部分的最大值沉到末尾。冒泡排序的时间复杂度为 O(n 的平方)，最好情况（已有序，带提前退出标志）为 O(n)，空间复杂度为 O(1)，是稳定排序。',128,'2026-11-20 21:02:01'),(20,6,3,'5.2 快速排序','快速排序（Quick Sort）采用分治策略：选定一个基准元素（pivot），通过一趟划分将序列分为两部分，左半部分元素均小于等于基准，右半部分均大于等于基准，再对两部分递归排序。快速排序平均时间复杂度为 O(n log n)，最坏情况（序列已有序且选首元素为基准）退化为 O(n 的平方)，空间复杂度平均为 O(log n)，是不稳定排序。',171,'2026-11-20 21:02:01'),(21,6,4,'5.3 归并排序','归并排序（Merge Sort）同样采用分治策略：将序列不断二分直到单个元素，再把两个有序子序列合并为一个有序序列。归并排序的时间复杂度稳定为 O(n log n)，空间复杂度为 O(n)，是稳定排序，适合对稳定性有要求的场景与外部排序。',119,'2026-11-20 21:02:01'),(22,7,1,'第1页','第6章 查找算法\n数据结构 课程资料',18,'2026-11-20 21:02:02'),(23,7,2,'第2页·6.1 顺序查找与二分查找','6.1 顺序查找与二分查找\n顺序查找从表头开始逐个比较，时间复杂度 O(n)，对表无序性无要求。\n二分查找要求表有序，每次将查找区间缩小一半，时间复杂度 O(log n)。\n二分查找mid = (low + high) / 2，比较目标与mid元素后收缩区间。',130,'2026-11-20 21:02:02'),(24,7,3,'第3页·6.2 二叉排序树','6.2 二叉排序树\n二叉排序树（BST）：左子树所有结点值小于根，右子树所有结点值大于根。\nBST 的中序遍历得到递增有序序列。\n查找、插入的平均时间复杂度为 O(log n)，最坏（有序插入退化为链）为 O(n)。',108,'2026-11-20 21:02:02');
/*!40000 ALTER TABLE `doc_segment` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `document`
--

DROP TABLE IF EXISTS `document`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `document` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `title` varchar(200) NOT NULL COMMENT '文档标题（必填）',
  `file_name` varchar(255) NOT NULL COMMENT '原始文件名',
  `file_path` varchar(255) NOT NULL COMMENT '服务器存储路径（UUID 重命名）',
  `file_format` varchar(10) NOT NULL COMMENT 'docx / md / pptx（BR-文档-09 白名单）',
  `file_size` bigint(20) NOT NULL COMMENT '字节数，≤ 20MB（20×1024×1024=20971520）',
  `uploader_id` bigint(20) NOT NULL COMMENT '创建人（自审校验依据，BR-文档-03）',
  `status` varchar(20) NOT NULL DEFAULT 'draft' COMMENT 'draft/pending/parsing/published/rejected/parse_failed/offline',
  `deleted` tinyint(1) NOT NULL DEFAULT '0' COMMENT '逻辑删除标记（BR-文档-07，0/1）',
  `reject_reason` varchar(500) DEFAULT NULL COMMENT '驳回原因（驳回必填，重传后保留可查）',
  `fail_reason` varchar(500) DEFAULT NULL COMMENT '解析失败原因',
  `excerpt` varchar(500) DEFAULT NULL COMMENT '解析后生成的内容摘要（审核卡片展示）',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `submitted_at` datetime DEFAULT NULL COMMENT '提交审核时间',
  `published_at` datetime DEFAULT NULL COMMENT '发布时间',
  PRIMARY KEY (`id`),
  KEY `idx_doc_uploader` (`uploader_id`),
  KEY `idx_doc_status` (`status`),
  KEY `idx_doc_deleted` (`deleted`),
  KEY `idx_doc_created` (`created_at`),
  CONSTRAINT `fk_doc_uploader` FOREIGN KEY (`uploader_id`) REFERENCES `user` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=10 DEFAULT CHARSET=utf8mb4 COMMENT='课程资料文档表（状态机+逻辑删除）';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `document`
--

LOCK TABLES `document` WRITE;
/*!40000 ALTER TABLE `document` DISABLE KEYS */;
INSERT INTO `document` VALUES (1,'数据结构第4章笔记（修订版）','test-notes.md','7004eb6f-93c1-4a1c-b1fd-ed2680da15f3.md','md',91,1,'parsing',1,'章节顺序需要调整，请重排后重传',NULL,NULL,'2026-10-24 17:26:41','2026-10-24 17:27:01',NULL),(2,'数据结构第4章笔记','test-notes.md','806e18f3-8b5c-4058-a630-e8ff63822559.md','md',18,1,'pending',1,NULL,NULL,NULL,'2026-10-24 17:28:46','2026-10-24 17:28:59',NULL),(3,'线性表与链表笔记（修订版）','test-notes.md','5f7f0d54-4ff2-419b-895b-3e5026085f72.md','md',91,1,'parsing',1,'示例代码缺少图示，建议补充',NULL,NULL,'2026-10-24 18:20:10','2026-10-24 18:20:10',NULL),(4,'第3章 栈与队列','数据结构-第3章-栈与队列.md','56f4f21f-067b-4f76-a9ca-de2435af6c90.md','md',2081,1,'published',0,NULL,NULL,'栈是一种只能在一端进行插入或删除操作的线性表。栈的特性是后进先出（LIFO，Last In First Out），最后入栈的元素最先被弹出。允许插入和删除的一端称为栈顶（top），另一端称为栈底（bottom）。','2026-11-20 21:01:44','2026-11-20 21:01:44','2026-11-20 21:02:00'),(5,'第4章 图与遍历','数据结构-第4章-图与遍历.md','15084a2f-1ed3-4e28-9929-93b80d2df67f.md','md',1701,1,'published',0,NULL,NULL,'图（Graph）由顶点集 V 和边集 E 组成，记作 G=(V,E)。边没有方向的图称为无向图，边有方向的图称为有向图。若任意两个顶点之间都有边相连，则称为完全图。','2026-11-20 21:01:45','2026-11-20 21:01:45','2026-11-20 21:02:01'),(6,'第5章 排序算法','数据结构-第5章-排序算法.docx','bc779b3b-00e1-4965-a030-9b9af0fec77c.docx','docx',1684,1,'published',0,NULL,NULL,'排序是将一组数据按照某种规则重新排列的过程。评价排序算法的两个重要指标是时间复杂度与稳定性：稳定性指排序后相等元素的相对先后顺序保持不变。','2026-11-20 21:01:45','2026-11-20 21:01:45','2026-11-20 21:02:01'),(7,'第6章 查找算法','数据结构-第6章-查找算法.pptx','2bd6124e-ad19-4265-ae67-044c0c09a8b8.pptx','pptx',30431,1,'published',0,NULL,NULL,'第6章 查找算法 数据结构 课程资料','2026-11-20 21:01:45','2026-11-20 21:01:45','2026-11-20 21:02:02'),(8,'第7章 补充讲义：哈希表','demo-doc-a.md','a89fd43f-33d9-4e26-aa52-d5871de850b8.md','md',1315,1,'pending',0,NULL,NULL,NULL,'2026-11-20 21:01:45','2026-11-20 21:01:45',NULL),(9,'考试范围题说明（草稿）','demo-doc-b.md','d27ec8e0-38a2-4360-8e90-23157b7a8a15.md','md',99,1,'rejected',0,'内容不完整，正文仅有一页，缺少章节小结与练习题，请补充后重新提交。',NULL,NULL,'2026-11-20 21:01:45','2026-11-20 21:01:45',NULL);
/*!40000 ALTER TABLE `document` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `feedback`
--

DROP TABLE IF EXISTS `feedback`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `feedback` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `qa_record_id` bigint(20) NOT NULL COMMENT '关联问答；UK 兜底"同一问答限一条"（ADR-04）',
  `student_id` bigint(20) NOT NULL COMMENT '反馈人（须为记录本人）',
  `type` varchar(10) NOT NULL COMMENT 'useful / useless（必选，BR-反馈-01）',
  `comment` varchar(500) DEFAULT NULL COMMENT '备注说明（comment 为 MySQL 关键字，加反引号）',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '反馈时间',
  `review_status` varchar(10) NOT NULL DEFAULT 'pending' COMMENT 'pending/confirmed/ignored（复核状态）',
  `reviewed_by` bigint(20) DEFAULT NULL COMMENT '复核管理员（留痕）',
  `reviewed_at` datetime DEFAULT NULL COMMENT '复核时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_feedback_record` (`qa_record_id`),
  KEY `fk_feedback_student` (`student_id`),
  KEY `fk_feedback_reviewer` (`reviewed_by`),
  CONSTRAINT `fk_feedback_record` FOREIGN KEY (`qa_record_id`) REFERENCES `qa_record` (`id`),
  CONSTRAINT `fk_feedback_reviewer` FOREIGN KEY (`reviewed_by`) REFERENCES `user` (`id`),
  CONSTRAINT `fk_feedback_student` FOREIGN KEY (`student_id`) REFERENCES `user` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=4 DEFAULT CHARSET=utf8mb4 COMMENT='反馈表（与问答一对一，ADR-04）';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `feedback`
--

LOCK TABLES `feedback` WRITE;
/*!40000 ALTER TABLE `feedback` DISABLE KEYS */;
INSERT INTO `feedback` VALUES (1,2,3,'useless','希望老师尽快补充考试范围相关的课程资料。','2026-11-20 19:15:42','pending',NULL,NULL),(2,8,3,'useful','希望有更具体的例子可以看','2026-11-20 21:16:35','pending',NULL,NULL),(3,9,4,'useless','不详细','2026-11-20 22:39:13','pending',NULL,NULL);
/*!40000 ALTER TABLE `feedback` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `qa_record`
--

DROP TABLE IF EXISTS `qa_record`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `qa_record` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `student_id` bigint(20) NOT NULL COMMENT '提问人（数据范围校验，BR-记录-01）',
  `question` varchar(500) NOT NULL COMMENT '问题原文（非空校验 BR-问答-01）',
  `answer_type` varchar(20) NOT NULL COMMENT 'normal / no_evidence / model_unavailable（降级标记）',
  `answer` text COMMENT '答案正文（降级时为空）',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '提问时间',
  PRIMARY KEY (`id`),
  KEY `idx_qa_student` (`student_id`),
  KEY `idx_qa_created` (`created_at`),
  CONSTRAINT `fk_qa_student` FOREIGN KEY (`student_id`) REFERENCES `user` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=10 DEFAULT CHARSET=utf8mb4 COMMENT='问答记录表（正常+降级均入库）';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `qa_record`
--

LOCK TABLES `qa_record` WRITE;
/*!40000 ALTER TABLE `qa_record` DISABLE KEYS */;
INSERT INTO `qa_record` VALUES (1,3,'数据结构课程的第一章主要讲了哪些内容？','normal','第一章为绪论，主要介绍数据结构的基本概念、逻辑结构与存储结构的区别，以及算法的时间复杂度与空间复杂度分析方法（演示数据，正式回答随 M4 检索生成）。','2026-11-20 19:15:42'),(2,3,'操作系统期末考试的范围是什么？','no_evidence',NULL,'2026-11-20 19:15:42'),(3,3,'帮我直接写一篇课程论文','model_unavailable',NULL,'2026-11-20 19:15:42'),(4,3,'什么是栈的后进先出特性？','normal','栈的后进先出特性是指最后进入栈的元素最先被弹出。这种特性意味着栈中的元素遵循“先进后出”的原则。具体来说，栈顶元素是最后被插入的元素，也是最先被移除的元素 [1]。','2026-11-20 21:02:51'),(5,3,'二叉树有哪些遍历方式？','normal','二叉树的遍历方式包括：\n\n1. 中序遍历：BST的中序遍历得到递增有序序列 [1]。\n2. 广度优先遍历（BFS）：从起始顶点出发，先访问其所有未访问邻接点，再逐层向外扩展 [2]。\n3. 深度优先遍历（DFS）：从起始顶点出发，访问相邻未访问顶点并不断深入，直到无路可走再回溯 [3]。\n\n知识库中的资料未覆盖二叉树的其他遍历方式，建议补充相关课程资料。','2026-11-20 21:02:56'),(6,3,'什么是哈夫曼编码？','no_evidence',NULL,'2026-11-20 21:02:57'),(7,3,'二叉树是啥意思','no_evidence',NULL,'2026-11-20 21:02:57'),(8,3,'顺序表','normal','顺序表是一种线性表，它采用数组来实现，具有随机存取的特性。顺序表中的元素按照一定的顺序排列，可以通过下标直接访问任意位置的元素。顺序表的操作包括插入、删除、查找等，其中插入和删除操作通常在顺序表的尾部进行，时间复杂度均为 O(1)。顺序表需要预先分配存储空间，当栈满时需要扩容 [1]。','2026-11-20 21:16:02'),(9,4,'遍历方式','normal','结论：遍历方式包括广度优先遍历（BFS）和深度优先遍历（DFS）。\n\n说明：根据课程资料片段【1】和【2】，广度优先遍历（BFS）从起始顶点出发，先访问其所有未访问邻接点，再逐层向外扩展，需要借助队列实现；深度优先遍历（DFS）从起始顶点出发，访问相邻未访问顶点并不断深入，直到无路可走再回溯，可以借助栈或递归实现。','2026-11-20 22:38:49');
/*!40000 ALTER TABLE `qa_record` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `qa_source`
--

DROP TABLE IF EXISTS `qa_source`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `qa_source` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `qa_record_id` bigint(20) NOT NULL COMMENT '所属问答',
  `segment_id` bigint(20) NOT NULL COMMENT '引用片段（追溯原文用）',
  `doc_title_snapshot` varchar(200) NOT NULL COMMENT '文档名快照（ADR-06）',
  `location_snapshot` varchar(100) NOT NULL COMMENT '位置快照（ADR-06）',
  `snippet` text NOT NULL COMMENT '引用摘录快照（ADR-06）',
  `seq` int(11) NOT NULL DEFAULT '1' COMMENT '来源序号（答案内展示顺序）',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_source_record_seq` (`qa_record_id`,`seq`),
  KEY `idx_source_segment` (`segment_id`),
  CONSTRAINT `fk_source_record` FOREIGN KEY (`qa_record_id`) REFERENCES `qa_record` (`id`),
  CONSTRAINT `fk_source_segment` FOREIGN KEY (`segment_id`) REFERENCES `doc_segment` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=21 DEFAULT CHARSET=utf8mb4 COMMENT='来源引用快照表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `qa_source`
--

LOCK TABLES `qa_source` WRITE;
/*!40000 ALTER TABLE `qa_source` DISABLE KEYS */;
INSERT INTO `qa_source` VALUES (1,4,1,'第3章 栈与队列','3.1 栈的定义与特性','栈是一种只能在一端进行插入或删除操作的线性表。栈的特性是后进先出（LIFO，Last In First Out），最后入栈的元素最先被弹出。允许插入和删除的一端称为栈顶（top），另一端称为栈底（bottom）。',1),(2,4,2,'第3章 栈与队列','3.1 栈的定义与特性','栈的基本操作包括：入栈（push）将元素压入栈顶；出栈（pop）将栈顶元素弹出；取栈顶元素（peek）只读取栈顶元素但不弹出；判断栈是否为空（isEmpty）。',2),(3,4,3,'第3章 栈与队列','3.2 栈的顺序存储与链式存储','栈的顺序存储使用数组实现，用一个整型变量 top 记录栈顶下标，入栈和出栈的时间复杂度均为 O(1)。顺序栈需要预先分配存储空间，栈满时需要扩容。',3),(4,4,9,'第3章 栈与队列','3.5 栈与队列的典型应用','栈的典型应用包括：括号匹配、表达式求值、函数调用栈、深度优先搜索（DFS）与递归的非递归实现。',4),(5,4,4,'第3章 栈与队列','3.2 栈的顺序存储与链式存储','栈的链式存储使用单链表实现，头结点作为栈顶，入栈和出栈采用头插法，时间复杂度均为 O(1)，不需要预先分配空间。',5),(6,5,24,'第6章 查找算法','第3页·6.2 二叉排序树','6.2 二叉排序树\n二叉排序树（BST）：左子树所有结点值小于根，右子树所有结点值大于根。\nBST 的中序遍历得到递增有序序列。\n查找、插入的平均时间复杂度为 O(log n)，最坏（有序插入退化为链）为 O(n)。',1),(7,5,15,'第4章 图与遍历','4.3 广度优先遍历','广度优先遍历（BFS，Breadth First Search）从起始顶点出发，先访问其所有未访问邻接点，再逐层向外扩展。BFS 需要借助队列实现：顶点出队时将其所有未访问邻接点依次入队。',2),(8,5,13,'第4章 图与遍历','4.2 深度优先遍历','深度优先遍历（DFS，Depth First Search）从起始顶点出发，访问相邻未访问顶点并不断深入，直到无路可走再回溯。DFS 可以借助栈或递归实现。',3),(9,5,23,'第6章 查找算法','第2页·6.1 顺序查找与二分查找','6.1 顺序查找与二分查找\n顺序查找从表头开始逐个比较，时间复杂度 O(n)，对表无序性无要求。\n二分查找要求表有序，每次将查找区间缩小一半，时间复杂度 O(log n)。\n二分查找mid = (low + high) / 2，比较目标与mid元素后收缩区间。',4),(10,5,3,'第3章 栈与队列','3.2 栈的顺序存储与链式存储','栈的顺序存储使用数组实现，用一个整型变量 top 记录栈顶下标，入栈和出栈的时间复杂度均为 O(1)。顺序栈需要预先分配存储空间，栈满时需要扩容。',5),(11,8,3,'第3章 栈与队列','3.2 栈的顺序存储与链式存储','栈的顺序存储使用数组实现，用一个整型变量 top 记录栈顶下标，入栈和出栈的时间复杂度均为 O(1)。顺序栈需要预先分配存储空间，栈满时需要扩容。',1),(12,8,23,'第6章 查找算法','第2页·6.1 顺序查找与二分查找','6.1 顺序查找与二分查找\n顺序查找从表头开始逐个比较，时间复杂度 O(n)，对表无序性无要求。\n二分查找要求表有序，每次将查找区间缩小一半，时间复杂度 O(log n)。\n二分查找mid = (low + high) / 2，比较目标与mid元素后收缩区间。',2),(13,8,24,'第6章 查找算法','第3页·6.2 二叉排序树','6.2 二叉排序树\n二叉排序树（BST）：左子树所有结点值小于根，右子树所有结点值大于根。\nBST 的中序遍历得到递增有序序列。\n查找、插入的平均时间复杂度为 O(log n)，最坏（有序插入退化为链）为 O(n)。',3),(14,8,19,'第5章 排序算法','5.1 冒泡排序','冒泡排序（Bubble Sort）重复走访待排序序列，依次比较相邻两个元素，若逆序则交换，每一趟将当前未排序部分的最大值沉到末尾。冒泡排序的时间复杂度为 O(n 的平方)，最好情况（已有序，带提前退出标志）为 O(n)，空间复杂度为 O(1)，是稳定排序。',4),(15,8,7,'第3章 栈与队列','3.4 循环队列','顺序队列存在\"假溢出\"问题：出队后队头空间无法再利用。循环队列将存储空间首尾相连成环，通过取模运算（rear+1）% capacity 计算队尾后继位置，解决假溢出。',5),(16,9,15,'第4章 图与遍历','4.3 广度优先遍历','广度优先遍历（BFS，Breadth First Search）从起始顶点出发，先访问其所有未访问邻接点，再逐层向外扩展。BFS 需要借助队列实现：顶点出队时将其所有未访问邻接点依次入队。',1),(17,9,13,'第4章 图与遍历','4.2 深度优先遍历','深度优先遍历（DFS，Depth First Search）从起始顶点出发，访问相邻未访问顶点并不断深入，直到无路可走再回溯。DFS 可以借助栈或递归实现。',2),(18,9,19,'第5章 排序算法','5.1 冒泡排序','冒泡排序（Bubble Sort）重复走访待排序序列，依次比较相邻两个元素，若逆序则交换，每一趟将当前未排序部分的最大值沉到末尾。冒泡排序的时间复杂度为 O(n 的平方)，最好情况（已有序，带提前退出标志）为 O(n)，空间复杂度为 O(1)，是稳定排序。',3),(19,9,3,'第3章 栈与队列','3.2 栈的顺序存储与链式存储','栈的顺序存储使用数组实现，用一个整型变量 top 记录栈顶下标，入栈和出栈的时间复杂度均为 O(1)。顺序栈需要预先分配存储空间，栈满时需要扩容。',4),(20,9,23,'第6章 查找算法','第2页·6.1 顺序查找与二分查找','6.1 顺序查找与二分查找\n顺序查找从表头开始逐个比较，时间复杂度 O(n)，对表无序性无要求。\n二分查找要求表有序，每次将查找区间缩小一半，时间复杂度 O(log n)。\n二分查找mid = (low + high) / 2，比较目标与mid元素后收缩区间。',5);
/*!40000 ALTER TABLE `qa_source` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `user`
--

DROP TABLE IF EXISTS `user`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `user` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `username` varchar(50) NOT NULL COMMENT '登录名，唯一（注册校验+UK 兜底）',
  `password` varchar(100) NOT NULL COMMENT 'BCrypt 哈希，不存明文',
  `name` varchar(50) NOT NULL COMMENT '显示昵称',
  `role` varchar(10) NOT NULL COMMENT 'student / teacher / admin',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_username` (`username`)
) ENGINE=InnoDB AUTO_INCREMENT=5 DEFAULT CHARSET=utf8mb4 COMMENT='三类角色账号表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `user`
--

LOCK TABLES `user` WRITE;
/*!40000 ALTER TABLE `user` DISABLE KEYS */;
INSERT INTO `user` VALUES (1,'teacher1','$2a$10$4THBd776oTF2qK3kUjkywOYlcIEEo.jxIYt139aY0qOpKkiRRuuXy','演示教师','teacher','2026-10-24 17:04:08'),(2,'admin1','$2a$10$BzmtWg/hHAWqwTK4.AhbW.7rPuB.a.f7JWAwdtW1nYDW.X0dq782q','演示管理员','admin','2026-10-24 17:04:08'),(3,'student1','$2a$10$iuN9poIzULNVKKvKPR.cd.RCxhO0uL7CzDVhtGGRwnnYX2SfolCuy','小明','student','2026-10-24 17:04:42'),(4,'student02','$2a$10$f.r4XH8HCLPrcTguwryApOHvOFNCcv.Vqx90ooFoxF2FtzsF46UQ2','student02','student','2026-11-20 22:38:20');
/*!40000 ALTER TABLE `user` ENABLE KEYS */;
UNLOCK TABLES;
/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;

-- Dump completed on 2026-11-28 20:58:42
