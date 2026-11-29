const test = require('node:test');
const fs = require('node:fs');
const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require('@firebase/rules-unit-testing');

const PROJECT_ID = 'demo-no-project';
const DATABASE_ID = 'ai-studio-android-journala-7f30fae4-f01d-4fd6-977d-b951aa69b77e';

let testEnv;

function validSnapshot(overrides = {}) {
  return {
    payloadJson: '{"version":1,"trades":[]}',
    updatedAtMillis: Date.now(),
    tradeCount: 3,
    deviceName: 'Google Pixel 9',
    updatedAt: new Date(Date.now() - 1000),
    ...overrides,
  };
}

test.before(async () => {
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      host: '127.0.0.1',
      port: 8085,
      rules: fs.readFileSync('firestore.rules', 'utf8'),
    },
  });
});

test.after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

test.beforeEach(async () => {
  await testEnv.clearFirestore();
});

test('unauthenticated client cannot read or write sync_state/latest', async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore(DATABASE_ID);
  const docRef = unauthDb.doc('users/alice/sync_state/latest');
  await assertFails(docRef.get());
  await assertFails(docRef.set(validSnapshot()));
});

test('authenticated owner can create, read, update, and delete own sync_state/latest', async () => {
  const aliceDb = testEnv.authenticatedContext('alice').firestore(DATABASE_ID);
  const docRef = aliceDb.doc('users/alice/sync_state/latest');

  await assertSucceeds(docRef.set(validSnapshot({ tradeCount: 2 })));
  await assertSucceeds(docRef.get());
  await assertSucceeds(docRef.set(validSnapshot({ tradeCount: 5, deviceName: 'Samsung S25' })));
  await assertSucceeds(docRef.delete());
});

test('cross-user read, write, and delete are strictly denied', async () => {
  const aliceDb = testEnv.authenticatedContext('alice').firestore(DATABASE_ID);
  const bobDb = testEnv.authenticatedContext('bob').firestore(DATABASE_ID);

  await assertSucceeds(aliceDb.doc('users/alice/sync_state/latest').set(validSnapshot()));

  const bobRef = bobDb.doc('users/alice/sync_state/latest');
  await assertFails(bobRef.get());
  await assertFails(bobRef.set(validSnapshot({ tradeCount: 99 })));
  await assertFails(bobRef.delete());
});

test('listing sync_state collection and writing non-latest docId are denied', async () => {
  const aliceDb = testEnv.authenticatedContext('alice').firestore(DATABASE_ID);
  await assertFails(aliceDb.collection('users/alice/sync_state').get());
  await assertFails(aliceDb.doc('users/alice/sync_state/other').set(validSnapshot()));
  await assertFails(aliceDb.doc('users/alice/other_col/latest').set(validSnapshot()));
});

test('rejects shadow fields, negative tradeCount, oversized deviceName, and future updatedAt', async () => {
  const aliceDb = testEnv.authenticatedContext('alice').firestore(DATABASE_ID);
  const docRef = aliceDb.doc('users/alice/sync_state/latest');

  // Extra shadow field
  await assertFails(docRef.set(validSnapshot({ admin: true })));
  // Negative tradeCount
  await assertFails(docRef.set(validSnapshot({ tradeCount: -1 })));
  // Oversized deviceName (> 120 chars)
  await assertFails(docRef.set(validSnapshot({ deviceName: 'X'.repeat(121) })));
  // Empty payloadJson (< 2 chars)
  await assertFails(docRef.set(validSnapshot({ payloadJson: '' })));
  // Future timestamp
  await assertFails(docRef.set(validSnapshot({ updatedAt: new Date(Date.now() + 60000) })));
});
