export const inviteChannelConfig = {
  officialAccountName: 'Know Flow 管理员',
  replyKeywords: ['INVITE'],
  qrCodeImageUrl: ''
} as const;

export function buildInviteChannelGuide() {
  return [
    '获取 Know Flow 邀请码方式：',
    `1. 联系 ${inviteChannelConfig.officialAccountName} 申请注册邀请码`,
    `2. 沟通备注关键词：【${inviteChannelConfig.replyKeywords.join('】、【')}】`,
    '3. 收到邀请码后，回到注册页继续完成注册'
  ].join('\n');
}

export function buildInviteCodeShareMessage(shareLink: string, inviteCode: string) {
  return [
    'Know Flow 正在内测，欢迎体验企业级 RAG 知识库。',
    `邀请码：${inviteCode}`,
    `注册链接：${shareLink}`,
    '',
    `如需额外邀请码，请联系 ${inviteChannelConfig.officialAccountName} 获取。`
  ].join('\n');
}
