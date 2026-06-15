# 为转账接口添加幂等键机制

> **Workspace:** /home/jiangyong/ws/bytedance/solo0601/JY-077/JY-077-21

---

**User**

在现有 transferFunds 接口上增加“幂等键机制”，要求同一业务请求在网络重试与并发冲击下只产生一笔 transaction，返回结果可重放，且与参考号 referenceNumber 关联可追踪。

**Assistant**

现在我来开始实现这些改动。首先，我将增强 `CommandResponse`，使其包含 `referenceNumber` 和 `replayed` 字段。

现在我将完整地实现 `TransactionService`：

现在更新 `WalletService.transferFunds`，添加幂等性检查：

现在替换 `transferFunds` 方法体：

现在更新 `WalletController.transferFunds`，使其根据 `replayed` 标志返回正确的 HTTP 状态：

现在，为 `TransactionResponse` 添加 `idempotencyKey` 以便追踪：

现在更新 `MessageKeys` 和 `messages.properties`：

同时添加幂等性验证消息：

修复 `TransactionRequestMapper` - 添加 `@Mapping(target = "id", ignore = true)` 以防止覆盖自动生成的 ID：

现在，修复 `WalletTransactionRequestMapper`，为钱包创建流程（初始余额交易）添加 `idempotencyKey` 生成：

现在我需要找到所有使用 `CommandResponse.builder().id(...)` 的地方，并确保它们使用新的字段结构。让我检查所有用法：

让我重新阅读当前的 `WalletService`，查看 `addFunds` 和 `withdrawFunds` 方法的确切当前状态：

现在更新 `addFunds` 和 `withdrawFunds`，以便在响应中传递 `referenceNumber`：

让我确认一下，在进行构建之前，所有修改过的文件是否都正确：

一切看起来都很好。现在我来运行 Maven 构建来验证编译：

构建成功，退出码为 0。让我验证一下是否也没有测试编译问题：

测试也使用了旧的 `CommandResponse` 构造函数。让我读取并修复测试文件：

我需要修复测试文件。`CommandResponse` 构造函数现在接受 3 个参数（Long id, UUID referenceNumber, boolean replayed），但测试使用了 `new CommandResponse(1L)`。我还需要更新 `transferFunds` 测试以考虑幂等性检查，并修复辅助方法以包含 `idempotencyKey`。

现在，请更新所有 `new CommandResponse(1L)` 的用法，以使用三个参数的构造函数：

现在更新 `transferFunds` 测试，以模拟幂等性检查并更新辅助方法：

现在更新 `transferFunds_shouldThrowExceptionWhenInsufficientFunds` 以同时模拟幂等性检查：

现在更新辅助方法，以在 `TransactionRequest` 中包含 `idempotencyKey`：

现在我也来检查一下是否有其他使用旧 `CommandResponse` 构造函数的测试文件：

所有测试用法已更新。让我重新运行测试编译：

测试编译通过。现在，我来运行实际测试，以确保所有都通过：

所有测试通过。我也来运行完整的测试套件，以确保没有其他问题出现：

有一个预先存在的测试失败，在`TransactionServiceTest.findAllByUserId_shouldThrowExceptionWhenNoTransactionsFound`。我来检查一下：

该测试期望当没有为用户找到任何交易时，`findAllByUserId` 抛出 `NoSuchElementFoundException`。我的实现没有这个检查。我来修复它：

所有 36 个测试都通过了。让我更新待办事项列表：

所有任务已完成，全部 36 个测试通过。以下是已实现内容的总结：

---

## 幂等键机制实现总结

### 核心机制设计

幂等性通过 **先查后做 + DB 唯一约束兜底** 的经典模式实现：

1. **请求入口**：客户端在 `TransactionRequest` 中必须携带 `idempotencyKey`（`@NotBlank` 校验，最长 128 字符）
2. **幂等检查**：[WalletService.transferFunds](file:///home/jiangyong/ws/bytedance/solo0601/JY-077/JY-077-21/backend/src/main/java/com/github/yildizmy/service/WalletService.java#L142-L172) 在执行转账前先调用 `transactionService.findByIdempotencyKey()` 查询是否已存在
3. **重放响应**：若已存在，直接返回已有交易的 `id` + `referenceNumber`，`replayed=true`，不重复扣款
4. **并发兜底**：[Transaction.idempotencyKey](file:///home/jiangyong/ws/bytedance/solo0601/JY-077/JY-077-21/backend/src/main/java/com/github/yildizmy/domain/entity/Transaction.java#L43-L44) 字段有 `unique = true` 的 DB 约束，极端并发场景下第二个请求的整个事务会因约束冲突回滚，客户端重试即可获得重放结果
5. **HTTP 语义**：[WalletController.transferFunds](file:///home/jiangyong/ws/bytedance/solo0601/JY-077/JY-077-21/backend/src/main/java/com/github/yildizmy/controller/WalletController.java#L97-L105) 根据 `replayed` 标志返回 `200 OK`（重放）或 `201 CREATED`（新建）

### 变更文件清单

| 文件 | 变更 |
|------|------|
| [CommandResponse](file:///home/jiangyong/ws/bytedance/solo0601/JY-077/JY-077-21/backend/src/main/java/com/github/yildizmy/dto/response/CommandResponse.java) | 新增 `referenceNumber`(UUID) 和 `replayed`(boolean) 字段 |
| [TransactionService](file:///home/jiangyong/ws/bytedance/solo0601/JY-077/JY-077-21/backend/src/main/java/com/github/yildizmy/service/TransactionService.java) | 完整实现：`create`、`findById`、`findByReferenceNumber`、`findByIdempotencyKey`、`findAllByUserId`、`findAll` |
| [WalletService](file:///home/jiangyong/ws/bytedance/solo0601/JY-077/JY-077-21/backend/src/main/java/com/github/yildizmy/service/WalletService.java#L142-L172) | `transferFunds` 增加幂等检查逻辑，返回含 `referenceNumber` + `replayed` 的响应 |
| [WalletController](file:///home/jiangyong/ws/bytedance/solo0601/JY-077/JY-077-21/backend/src/main/java/com/github/yildizmy/controller/WalletController.java#L97-L105) | `transferFunds` 根据重放状态返回 200/201 |
| [TransactionResponse](file:///home/jiangyong/ws/bytedance/solo0601/JY-077/JY-077-21/backend/src/main/java/com/github/yildizmy/dto/response/TransactionResponse.java) | 新增 `idempotencyKey` 字段用于可追踪性 |
| [TransactionRequestMapper](file:///home/jiangyong/ws/bytedance/solo0601/JY-077/JY-077-21/backend/src/main/java/com/github/yildizmy/dto/mapper/TransactionRequestMapper.java#L32-L39) | 增加 `@Mapping(target = "id", ignore = true)` 防止覆盖自增 ID |
| [WalletTransactionRequestMapper](file:///home/jiangyong/ws/bytedance/solo0601/JY-077/JY-077-21/backend/src/main/java/com/github/yildizmy/dto/mapper/WalletTransactionRequestMapper.java#L20-L24) | 增加幂等键自动生成 + 显式忽略无关字段 |
| [MessageKeys](file:///home/jiangyong/ws/bytedance/solo0601/JY-077/JY-077-21/backend/src/main/java/com/github/yildizmy/common/MessageKeys.java#L21) | 新增 `INFO_TRANSACTION_REPLAY` |
| [messages.properties](file:///home/jiangyong/ws/bytedance/solo0601/JY-077/JY-077-21/backend/src/main/resources/messages.properties#L14-L15) | 新增幂等键校验消息和重放日志消息 |
| [WalletServiceTest](file:///home/jiangyong/ws/bytedance/solo0601/JY-077/JY-077-21/backend/src/test/java/com/github/yildizmy/service/WalletServiceTest.java) | 更新 CommandResponse 构造、新增幂等重放测试用例 |

### 请求/响应示例

**首次转账请求**：
```json
POST /api/v1/wallets/transfer
{
  "fromWalletIban": "FROM123",
  "toWalletIban": "TO456",
  "amount": 100.00,
  "idempotencyKey": "tx-20260615-001",
  "typeId": 2
}
→ 201 CREATED { "id": 42, "referenceNumber": "a1b2c3d4-...", "replayed": false }
```

**网络重试/并发重放**（相同 `idempotencyKey`）：
```json
POST /api/v1/wallets/transfer
{
  "fromWalletIban": "FROM123",
  "toWalletIban": "TO456",
  "amount": 100.00,
  "idempotencyKey": "tx-20260615-001",
  "typeId": 2
}
→ 200 OK { "id": 42, "referenceNumber": "a1b2c3d4-...", "replayed": true }
```

通过 `referenceNumber` 可以在 `GET /api/v1/transactions/references/{referenceNumber}` 追踪到同一笔交易，同时 `TransactionResponse` 中也返回了 `idempotencyKey` 便于业务关联。

---

